package org.gitanimals.rank.domain.history

import org.gitanimals.rank.domain.RankQueryRepository.RankType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface RankHistoryRepository: JpaRepository<RankHistory, Long> {

    fun findTop3ByRankTypeOrderByCreatedAtDesc(rankType: RankType): List<RankHistory>

    @Modifying
    @Query(
        """
            update RankHistory as r
            set r.winner.id = :anonymousId, r.winner.name = :anonymousName
            where r.winner.id = :winnerId and r.rankType = :rankType
        """
    )
    fun anonymizeWinner(
        @Param("winnerId") winnerId: Long,
        @Param("rankType") rankType: RankType,
        @Param("anonymousId") anonymousId: Long,
        @Param("anonymousName") anonymousName: String,
    )
}
