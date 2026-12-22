package org.gitanimals.supports.recap

data class YearlyContributions(
    val days: List<DailyContribution>,
    val lastYearTotal: Int,
)
