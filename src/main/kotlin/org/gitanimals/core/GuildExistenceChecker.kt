package org.gitanimals.core

fun interface GuildExistenceChecker {

    fun exists(guildId: Long): Boolean
}
