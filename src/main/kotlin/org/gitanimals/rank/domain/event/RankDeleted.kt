package org.gitanimals.rank.domain.event

import org.gitanimals.rank.domain.RankId
import org.gitanimals.rank.domain.RankQueryRepository

data class RankDeleted(
    val type: RankQueryRepository.RankType,
    val rankId: RankId,
)
