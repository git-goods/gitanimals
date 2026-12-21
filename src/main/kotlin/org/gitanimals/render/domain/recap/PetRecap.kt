package org.gitanimals.render.domain.recap

import org.gitanimals.render.domain.Persona
import java.time.ZoneOffset

data class PetRecap(
    val newPets: List<Persona>,
    val rarest: Persona?,
    val top: List<Persona>,
) {

    companion object {
        private const val TOP_SIZE = 3

        fun of(personas: List<Persona>, year: Int): PetRecap {
            val oldestFirst = personas.sortedBy { it.createdAt }
            val newPets = oldestFirst.filter { it.createdAt.atOffset(ZoneOffset.UTC).year == year }

            return PetRecap(
                newPets = newPets,
                // 정렬이 안정적이라 동률이면 먼저 온 펫이 앞선다.
                rarest = newPets.minByOrNull { it.getType().weight },
                top = oldestFirst.sortedByDescending { it.level() }.take(TOP_SIZE),
            )
        }
    }
}
