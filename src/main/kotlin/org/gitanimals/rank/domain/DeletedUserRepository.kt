package org.gitanimals.rank.domain

interface DeletedUserRepository {

    fun mark(userId: Long)

    fun isMarked(userId: Long): Boolean
}
