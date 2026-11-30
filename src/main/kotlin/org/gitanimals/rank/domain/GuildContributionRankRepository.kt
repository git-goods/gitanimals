package org.gitanimals.rank.domain

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface GuildContributionRankRepository : JpaRepository<GuildContributionRank, Long> {

    fun findByGuildId(guildId: Long): GuildContributionRank?

    // 해산이 커밋될 때까지 같은 길드의 랭킹이 저장되지 않게 잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GuildContributionRank as g where g.guildId = :guildId")
    fun findByGuildIdForUpdate(@Param("guildId") guildId: Long): GuildContributionRank?

    @Modifying
    @Query("update GuildContributionRank as g set g.weeklyContributions = 0")
    fun initialWeeklyRanks()
}
