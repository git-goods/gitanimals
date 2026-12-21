package org.gitanimals.render.app.response

import org.gitanimals.core.PersonaGrade
import org.gitanimals.core.PersonaType
import org.gitanimals.render.domain.Persona
import org.gitanimals.render.domain.recap.ContributionRecap
import org.gitanimals.render.domain.recap.DailyContribution
import org.gitanimals.render.domain.recap.PetRecap
import java.time.DayOfWeek

/**
 * 날짜와 시각은 String 으로 내려준다.
 * JacksonConfig 가 WRITE_DATES_AS_TIMESTAMPS 를 끄지 않아, LocalDate/Instant 를 그대로 두면 배열·숫자로 직렬화된다.
 */
data class RecapResponse(
    val username: String,
    val year: Int,
    val contribution: Contribution,
    val pets: Pets,
) {

    data class Contribution(
        val total: Int,
        val lastYearTotal: Int,
        val months: List<Int>,
        val busiestDay: Day?,
        val longestStreak: Streak?,
        val activeDayRate: Int,
        val weekdayRate: Int,
        val topDayOfWeek: TopDayOfWeek?,
        val days: List<Day>,
    )

    data class Day(
        val date: String,
        val count: Int,
    ) {
        companion object {
            fun from(day: DailyContribution) = Day(date = day.date.toString(), count = day.count)
        }
    }

    data class Streak(
        val from: String,
        val to: String,
        val days: Int,
    )

    data class TopDayOfWeek(
        val dayOfWeek: DayOfWeek,
        val rate: Int,
    )

    data class Pets(
        val newPets: List<Pet>,
        val rarest: Pet?,
        val top: List<Pet>,
    )

    data class Pet(
        val id: String,
        val type: PersonaType,
        val level: String,
        val grade: PersonaGrade,
        val dropRate: String,
        val joinedAt: String,
    ) {
        companion object {
            fun from(persona: Persona) = Pet(
                id = persona.id.toString(),
                type = persona.getType(),
                level = persona.level().toString(),
                grade = persona.getType().grade,
                dropRate = persona.getType().getDropRate(),
                joinedAt = persona.createdAt.toString(),
            )
        }
    }

    companion object {
        fun of(
            username: String,
            year: Int,
            contribution: ContributionRecap,
            pets: PetRecap,
        ) = RecapResponse(
            username = username,
            year = year,
            contribution = Contribution(
                total = contribution.total,
                lastYearTotal = contribution.lastYearTotal,
                months = contribution.months,
                busiestDay = contribution.busiestDay?.let { Day.from(it) },
                longestStreak = contribution.longestStreak?.let {
                    Streak(from = it.from.toString(), to = it.to.toString(), days = it.days)
                },
                activeDayRate = contribution.activeDayRate,
                weekdayRate = contribution.weekdayRate,
                topDayOfWeek = contribution.topDayOfWeek?.let {
                    TopDayOfWeek(dayOfWeek = it.dayOfWeek, rate = it.rate)
                },
                days = contribution.days.map { Day.from(it) },
            ),
            pets = Pets(
                newPets = pets.newPets.map { Pet.from(it) },
                rarest = pets.rarest?.let { Pet.from(it) },
                top = pets.top.map { Pet.from(it) },
            ),
        )
    }
}
