package org.gitanimals.supports.orchestrate

import org.gitanimals.core.GuildExistenceChecker
import org.gitanimals.guild.domain.GuildService
import org.springframework.stereotype.Component

@Component
class GuildServiceExistenceChecker(
    private val guildService: GuildService,
) : GuildExistenceChecker {

    override fun exists(guildId: Long): Boolean = guildService.existsById(guildId)
}
