package eu.clearsteps.app.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import eu.clearsteps.app.App
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val JOB_ID = 1
private const val EVERY_MILLIS = 15 * 60_000L

/** Reads the steps every 15 minutes while a widget is placed and the app may read in the background. */
class WidgetJob : JobService() {
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as App
        running = app.scope.launch {
            // The sync brings the widgets up to date.
            app.sync.sync()
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return false
    }

    companion object {
        fun plan(context: Context, run: Boolean) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (!run) scheduler.cancel(JOB_ID)
            // Planning it again would start its quarter of an hour anew.
            else if (scheduler.getPendingJob(JOB_ID) == null) {
                scheduler.schedule(
                    JobInfo.Builder(JOB_ID, ComponentName(context, WidgetJob::class.java))
                        .setPeriodic(EVERY_MILLIS)
                        .setPersisted(false)
                        .build(),
                )
            }
        }
    }
}
