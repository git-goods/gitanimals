package org.gitanimals.render.domain

import org.gitanimals.core.IdGenerator
import org.gitanimals.core.PersonaType
import org.gitanimals.render.domain.value.Contribution
import org.gitanimals.render.domain.value.Level
import java.time.Instant

fun user(
    id: Long = IdGenerator.generate(),
    name: String = "devxb",
    personas: MutableList<Persona> = mutableListOf(),
    contributions: MutableList<Contribution> = mutableListOf(),
    authInfo: UserAuthInfo? = UserAuthInfo(EntryPoint.GITHUB, id.toString()),
    visit: Long = 0L,
): User {
    return User(
        id = id,
        name = name,
        personas = personas,
        contributions = contributions,
        visit = visit,
        version = 0L,
        lastPersonaGivePoint = 0,
        authInfo = authInfo,
    )
}

fun persona(
    id: Long = IdGenerator.generate(),
    type: PersonaType = PersonaType.CAT,
    user: User,
    level: Long = 0,
    createdAt: Instant = Instant.now(),
) = Persona(
    id = id,
    type = type,
    level = Level(level),
    visible = false,
    appVisible = false,
    user = user,
).also { it.createdAt = createdAt }
