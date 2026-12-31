package eu.clearsteps.app.health

import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.AggregateRecordsGroupedByDurationResponse
import android.health.connect.AggregateRecordsRequest
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.LocalTimeRangeFilter
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.TimeRangeFilter
import android.health.connect.datatypes.StepsRecord
import android.os.Build
import android.os.OutcomeReceiver
import android.os.ext.SdkExtensions
import eu.clearsteps.app.core.DaySteps
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

const val READ_STEPS = "android.permission.health.READ_STEPS"
const val READ_IN_BACKGROUND = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"

/** The SDK extension of Android 14 from which the system counts steps by itself (ADR 0001). */
private const val COUNTING_EXTENSION = 20

/** Days per request, so that a long pause does not ask for thousands of hours at once. */
private const val CHUNK_DAYS = 30L

enum class Access { GRANTED, DENIED }

class StepSourceException(cause: Throwable) : Exception(cause)

interface StepSource {
    fun access(): Access
    fun backgroundAccess(): Access

    /** False: this Android 14 is too old to count by itself (SDK extension below 20). */
    val countsItself: Boolean

    /** Steps per local hour; hours without data are missing. Throws [StepSourceException]. */
    suspend fun hours(from: LocalDate, toInclusive: LocalDate): List<DaySteps>
}

class HealthConnectSource(private val context: Context) : StepSource {
    override fun access() = check(READ_STEPS)

    override fun backgroundAccess() = check(READ_IN_BACKGROUND)

    private fun check(right: String) =
        if (context.checkSelfPermission(right) == PackageManager.PERMISSION_GRANTED) Access.GRANTED else Access.DENIED

    override val countsItself: Boolean
        get() = SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= COUNTING_EXTENSION

    override suspend fun hours(from: LocalDate, toInclusive: LocalDate): List<DaySteps> {
        val zone = ZoneId.systemDefault()
        val hours = sortedMapOf<LocalDate, MutableMap<Int, Int>>()
        var start = from
        while (start <= toInclusive) {
            val end = minOf(start.plusDays(CHUNK_DAYS), toInclusive.plusDays(1))
            val local = LocalTimeRangeFilter.Builder()
                .setStartTime(start.atStartOfDay()).setEndTime(end.atStartOfDay()).build()
            for (bucket in read(local)) {
                val steps = bucket.get(StepsRecord.STEPS_COUNT_TOTAL) ?: continue
                // The offset is the one of the steps themselves, so a day stays the day it was there.
                val offset = bucket.getZoneOffset(StepsRecord.STEPS_COUNT_TOTAL) ?: continue
                val at = bucket.startTime.atOffset(offset).toLocalDateTime()
                if (at.toLocalDate() < from || at.toLocalDate() > toInclusive) continue
                hours.getOrPut(at.toLocalDate()) { mutableMapOf() }.merge(at.hour, steps.toInt(), Int::plus)
            }
            start = end
        }
        // Asked by local time, Health Connect drops steps of the hour that runs twice when the
        // clock goes back. Such a day is read again by points in time, in the zone of the phone,
        // unless it was recorded elsewhere: then it would be counted a second time at other hours.
        generateSequence(from) { it.plusDays(1) }
            .takeWhile { it <= toInclusive }
            .filter { Duration.between(it.atStartOfDay(zone), it.plusDays(1).atStartOfDay(zone)).toHours() > 24 }
            .forEach { day ->
                val again = byPointsInTime(day, zone)
                if (again != null) hours[day] = again
            }
        return hours.map { (day, byHour) -> DaySteps(day, byHour) }
    }

    /** Null when the day has no steps, or some that were recorded at an offset [zone] does not have that day. */
    private suspend fun byPointsInTime(day: LocalDate, zone: ZoneId): MutableMap<Int, Int>? {
        val own = setOf(day.atStartOfDay(zone).offset, day.plusDays(1).atStartOfDay(zone).offset)
        val range = TimeInstantRangeFilter.Builder()
            .setStartTime(day.atStartOfDay(zone).toInstant())
            .setEndTime(day.plusDays(1).atStartOfDay(zone).toInstant())
            .build()
        val hours = mutableMapOf<Int, Int>()
        for (bucket in read(range)) {
            val steps = bucket.get(StepsRecord.STEPS_COUNT_TOTAL) ?: continue
            if (bucket.getZoneOffset(StepsRecord.STEPS_COUNT_TOTAL) !in own) return null
            hours.merge(bucket.startTime.atZone(zone).hour, steps.toInt(), Int::plus)
        }
        return hours.takeIf { it.isNotEmpty() }
    }

    private suspend fun read(range: TimeRangeFilter): List<AggregateRecordsGroupedByDurationResponse<Long>> {
        try {
            val manager = context.getSystemService(HealthConnectManager::class.java)
            val request = AggregateRecordsRequest.Builder<Long>(range)
                .addAggregationType(StepsRecord.STEPS_COUNT_TOTAL)
                .build()
            return suspendCoroutine { done ->
                manager.aggregateGroupByDuration(
                    request, Duration.ofHours(1), Runnable::run,
                    object : OutcomeReceiver<List<AggregateRecordsGroupedByDurationResponse<Long>>, HealthConnectException> {
                        override fun onResult(result: List<AggregateRecordsGroupedByDurationResponse<Long>>) = done.resume(result)
                        override fun onError(error: HealthConnectException) = done.resumeWithException(error)
                    },
                )
            }
        } catch (e: HealthConnectException) {
            throw StepSourceException(e)
        } catch (e: RuntimeException) {
            // Access taken away between the check and the call, or a system without the service.
            throw StepSourceException(e)
        }
    }
}
