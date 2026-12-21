package org.gitanimals.render.domain.recap

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

data class ContributionRecap(
    val total: Int,
    val lastYearTotal: Int,
    val months: List<Int>,
    val busiestDay: DailyContribution?,
    val longestStreak: Streak?,
    val activeDayRate: Int,
    val weekdayRate: Int,
    val topDayOfWeek: TopDayOfWeek?,
    val days: List<DailyContribution>,
) {

    data class Streak(
        val from: LocalDate,
        val to: LocalDate,
        val days: Int,
    )

    data class TopDayOfWeek(
        val dayOfWeek: DayOfWeek,
        val rate: Int,
    )

    companion object {
        private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

        fun of(
            year: Int,
            days: List<DailyContribution>,
            lastYearTotal: Int,
            today: LocalDate,
        ): ContributionRecap {
            val passedDays = days
                .filter { it.date.year == year && it.date <= today }
                .sortedBy { it.date }
            val contributedDays = passedDays.filter { it.count > 0 }
            val total = contributedDays.sumOf { it.count }

            val months = MutableList(12) { 0 }
            contributedDays.forEach { months[it.date.monthValue - 1] += it.count }

            val weekdayTotal = contributedDays
                .filterNot { it.date.dayOfWeek in WEEKEND }
                .sumOf { it.count }

            return ContributionRecap(
                total = total,
                lastYearTotal = lastYearTotal,
                months = months,
                // maxByOrNull 은 동률이면 먼저 나온(이른) 날을 고른다.
                busiestDay = contributedDays.maxByOrNull { it.count },
                longestStreak = longestStreak(contributedDays),
                activeDayRate = percent(contributedDays.size, passedDays.size),
                weekdayRate = percent(weekdayTotal, total),
                topDayOfWeek = topDayOfWeek(contributedDays, total),
                days = passedDays,
            )
        }

        private fun longestStreak(contributedDays: List<DailyContribution>): Streak? =
            contributedDays
                // 날짜순 목록에서 (날짜 - 순번)은 연속된 날끼리 같다.
                .mapIndexed { index, day -> day.date.minusDays(index.toLong()) to day.date }
                .groupBy({ it.first }, { it.second })
                .values
                // maxByOrNull 은 동률이면 먼저 나온(이른) 구간을 고른다.
                .maxByOrNull { it.size }
                ?.let { Streak(from = it.first(), to = it.last(), days = it.size) }

        private fun topDayOfWeek(contributedDays: List<DailyContribution>, total: Int): TopDayOfWeek? =
            contributedDays
                .groupingBy { it.date.dayOfWeek }
                .fold(0) { sum, day -> sum + day.count }
                // 월요일부터 정렬해 두면 동률일 때 앞선 요일이 뽑힌다.
                .toSortedMap()
                .maxByOrNull { it.value }
                ?.let { (dayOfWeek, count) -> TopDayOfWeek(dayOfWeek = dayOfWeek, rate = percent(count, total)) }

        private fun percent(numerator: Int, denominator: Int): Int {
            if (denominator == 0) {
                return 0
            }
            return (numerator * 100.0 / denominator).roundToInt()
        }
    }
}
