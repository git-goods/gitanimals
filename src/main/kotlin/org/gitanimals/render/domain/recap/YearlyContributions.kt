package org.gitanimals.render.domain.recap

data class YearlyContributions(
    val days: List<DailyContribution>,
    val lastYearTotal: Int,
)
