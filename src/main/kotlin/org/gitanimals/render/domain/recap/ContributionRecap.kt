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

        private fun longestStreak(contributedDays: List<DailyContribution>): Streak? {
            var longest: Streak? = null
            var from: LocalDate? = null
            var previous: LocalDate? = null
            var length = 0

            contributedDays.forEach { day ->
                if (previous != null && previous!!.plusDays(1) == day.date) {
                    length += 1
                } else {
                    from = day.date
                    length = 1
                }
                previous = day.date

                if (longest == null || length > longest!!.days) {
                    longest = Streak(from = from!!, to = day.date, days = length)
                }
            }

            return longest
        }

        private fun topDayOfWeek(contributedDays: List<DailyContribution>, total: Int): TopDayOfWeek? {
            val countByDayOfWeek = contributedDays
                .groupBy { it.date.dayOfWeek }
                .mapValues { (_, days) -> days.sumOf { it.count } }

            return DayOfWeek.entries
                .filter { it in countByDayOfWeek }
                .maxByOrNull { countByDayOfWeek.getValue(it) }
                ?.let { TopDayOfWeek(dayOfWeek = it, rate = percent(countByDayOfWeek.getValue(it), total)) }
        }

        private fun percent(numerator: Int, denominator: Int): Int {
            if (denominator == 0) {
                return 0
            }
            return (numerator * 100.0 / denominator).roundToInt()
        }
    }
}
