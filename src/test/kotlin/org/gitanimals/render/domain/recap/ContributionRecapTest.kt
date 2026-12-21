package org.gitanimals.render.domain.recap

import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.DayOfWeek
import java.time.LocalDate

@DisplayName("ContributionRecap 클래스의")
internal class ContributionRecapTest : DescribeSpec({

    describe("of 메소드는") {
        it("월별 합계, 가장 바쁜 날, 최장 연속 기여를 계산한다") {
            // 2026-01-29(목) ~ 02-04(수)
            val recap = ContributionRecap.of(
                2026,
                days("2026-01-29", 2, 0, 5, 5, 1, 1, 0),
                10,
                LocalDate.parse("2026-12-31"),
            )

            recap.total shouldBe 14
            recap.lastYearTotal shouldBe 10
            recap.months shouldBe listOf(7, 7, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
            recap.busiestDay shouldBe DailyContribution(LocalDate.parse("2026-01-31"), 5)
            recap.longestStreak shouldBe ContributionRecap.Streak(
                LocalDate.parse("2026-01-31"),
                LocalDate.parse("2026-02-03"),
                4,
            )
            recap.activeDayRate shouldBe 71
            recap.weekdayRate shouldBe 29
            recap.topDayOfWeek shouldBe ContributionRecap.TopDayOfWeek(DayOfWeek.SATURDAY, 36)
        }

        it("기여가 없으면 0과 null을 돌려준다") {
            val recap = ContributionRecap.of(
                2026,
                days("2026-01-01", 0, 0, 0),
                0,
                LocalDate.parse("2026-12-31"),
            )

            recap.total shouldBe 0
            recap.busiestDay shouldBe null
            recap.longestStreak shouldBe null
            recap.topDayOfWeek shouldBe null
            recap.activeDayRate shouldBe 0
            recap.weekdayRate shouldBe 0
        }

        it("오늘 이후 날짜는 버린다") {
            val recap = ContributionRecap.of(
                2026,
                days("2026-01-01", 1, 1, 0, 0),
                0,
                LocalDate.parse("2026-01-02"),
            )

            recap.days.size shouldBe 2
            recap.activeDayRate shouldBe 100
        }

        it("입력이 비어 있어도 months 는 길이 12 다") {
            val recap = ContributionRecap.of(2026, emptyList(), 0, LocalDate.parse("2026-01-01"))

            recap.months shouldBe List(12) { 0 }
        }

        it("연속 기여 길이가 같으면 이른 쪽을 고른다") {
            val recap = ContributionRecap.of(
                2026,
                days("2026-03-01", 1, 1, 0, 1, 1, 0, 1),
                0,
                LocalDate.parse("2026-12-31"),
            )

            recap.longestStreak shouldBe ContributionRecap.Streak(
                LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-02"),
                2,
            )
        }

        it("요청한 연도가 아닌 날짜는 버린다") {
            val recap = ContributionRecap.of(
                2026,
                days("2025-12-31", 9, 1),
                0,
                LocalDate.parse("2026-12-31"),
            )

            recap.total shouldBe 1
            recap.months[11] shouldBe 0
            recap.days shouldBe listOf(DailyContribution(LocalDate.parse("2026-01-01"), 1))
        }
    }
})

private fun days(start: String, vararg counts: Int): List<DailyContribution> =
    counts.mapIndexed { index, count ->
        DailyContribution(LocalDate.parse(start).plusDays(index.toLong()), count)
    }
