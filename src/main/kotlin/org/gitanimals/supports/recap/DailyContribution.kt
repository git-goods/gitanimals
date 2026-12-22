package org.gitanimals.supports.recap

import java.time.LocalDate

data class DailyContribution(
    val date: LocalDate,
    val count: Int,
)
