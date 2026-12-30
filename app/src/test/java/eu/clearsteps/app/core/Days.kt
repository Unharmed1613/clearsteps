package eu.clearsteps.app.core

import java.time.LocalDate

internal val wednesday: LocalDate = LocalDate.of(2026, 12, 30)

internal fun day(d: LocalDate, vararg h: Pair<Int, Int>) = DaySteps(d, mapOf(*h))
