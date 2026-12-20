package com.ramitsuri.repository.interfaces

import com.ramitsuri.models.ActiveStatus
import com.ramitsuri.models.RepeatUnit
import com.ramitsuri.models.Task
import java.time.Instant
import java.time.LocalDateTime

interface TasksRepository {
    suspend fun add(
        name: String,
        description: String,
        dueDate: LocalDateTime,
        repeatValue: Int,
        repeatUnit: RepeatUnit,
        repeatEndDate: LocalDateTime?,
        houseId: String,
        memberId: String,
        rotateMember: Boolean,
        createdDate: Instant,
        status: ActiveStatus,
        clientRequestId: String? = null
    ): Task?

    suspend fun delete(): Int

    suspend fun edit(
        id: String,
        name: String,
        description: String,
        dueDate: LocalDateTime,
        repeatValue: Int,
        repeatUnit: RepeatUnit,
        repeatEndDate: LocalDateTime?,
        rotateMember: Boolean,
        status: ActiveStatus
    ): Boolean

    suspend fun get(): List<Task>

    suspend fun getForHouses(houseIds: List<String>): List<Task>

    suspend fun get(id: String): Task?

    suspend fun get(ids: List<String>): List<Task>
}