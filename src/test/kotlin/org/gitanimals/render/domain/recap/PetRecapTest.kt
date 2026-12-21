package org.gitanimals.render.domain.recap

import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.gitanimals.core.PersonaType
import org.gitanimals.render.domain.persona
import org.gitanimals.render.domain.user
import java.time.Instant

@DisplayName("PetRecap 클래스의")
internal class PetRecapTest : DescribeSpec({

    val user = user()
    val rareType = PersonaType.entries.minBy { it.weight }
    val commonType = PersonaType.entries.maxBy { it.weight }

    describe("of 메소드는") {
        it("올해 온 펫, 그중 가장 희귀한 펫, 레벨 상위 3마리를 고른다") {
            val old = persona(type = commonType, user = user, level = 300, createdAt = Instant.parse("2025-12-31T23:59:59Z"))
            val a = persona(type = commonType, user = user, level = 10, createdAt = Instant.parse("2026-03-01T00:00:00Z"))
            val b = persona(type = rareType, user = user, level = 50, createdAt = Instant.parse("2026-01-01T00:00:00Z"))
            val c = persona(type = commonType, user = user, level = 50, createdAt = Instant.parse("2026-02-01T00:00:00Z"))

            val recap = PetRecap.of(listOf(old, a, b, c), 2026)

            recap.newPets.map { it.id } shouldBe listOf(b.id, c.id, a.id)
            recap.rarest!!.id shouldBe b.id
            recap.top.map { it.id } shouldBe listOf(old.id, b.id, c.id)
        }

        it("펫이 적거나 올해 새 펫이 없어도 동작한다") {
            val only = persona(type = commonType, user = user, level = 1, createdAt = Instant.parse("2024-01-01T00:00:00Z"))

            val recap = PetRecap.of(listOf(only), 2026)

            recap.newPets shouldBe emptyList()
            recap.rarest shouldBe null
            recap.top.map { it.id } shouldBe listOf(only.id)
        }

        it("펫이 없으면 모두 비어 있다") {
            PetRecap.of(emptyList(), 2026) shouldBe PetRecap(emptyList(), null, emptyList())
        }
    }
})
