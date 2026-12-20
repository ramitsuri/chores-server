package com.ramitsuri.repository.local

import com.ramitsuri.models.ActiveStatus
import com.ramitsuri.models.RepeatUnit
import com.ramitsuri.testutils.BaseNeedsDatabaseTest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime

class LocalTasksRepositoryTest : BaseNeedsDatabaseTest() {

    @Test
    fun add_succeedsAndReturnsTask() = runTest {
        val createDateTime = Instant.parse("2025-01-01T12:00:00Z")
        val dueDateTime = LocalDateTime.parse("2025-01-02T12:00:00")
        val member = testAppContainer.membersRepository.add("Member 1", createDateTime)!!
        val house = testAppContainer.housesRepository.add("House 1", member.id, createDateTime, ActiveStatus.ACTIVE)!!

        val task = testAppContainer.tasksRepository.add(
            name = "Test Task",
            description = "Test Desc",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.DAY,
            repeatEndDate = null,
            houseId = house.id,
            memberId = member.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE,
            clientRequestId = "req_1"
        )

        assertNotNull(task)
        assertEquals("Test Task", task?.name)
        assertEquals(house.id, task?.houseId)
        assertEquals(1, testAppContainer.tasksRepository.get().size)
    }

    @Test
    fun add_withSameClientRequestIdTwice_returnsExistingTaskAndLeavesRowCountAtOne() = runTest {
        val createDateTime = Instant.parse("2025-01-01T12:00:00Z")
        val dueDateTime = LocalDateTime.parse("2025-01-02T12:00:00")
        val member = testAppContainer.membersRepository.add("Member 1", createDateTime)!!
        val house = testAppContainer.housesRepository.add("House 1", member.id, createDateTime, ActiveStatus.ACTIVE)!!

        val task1 = testAppContainer.tasksRepository.add(
            name = "Test Task 1",
            description = "Test Desc 1",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.DAY,
            repeatEndDate = null,
            houseId = house.id,
            memberId = member.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE,
            clientRequestId = "same_req_id"
        )
        assertNotNull(task1)

        val task2 = testAppContainer.tasksRepository.add(
            name = "Test Task 2",
            description = "Test Desc 2",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.DAY,
            repeatEndDate = null,
            houseId = house.id,
            memberId = member.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE,
            clientRequestId = "same_req_id"
        )

        assertNotNull(task2)
        assertEquals(task1?.id, task2?.id)
        assertEquals(1, testAppContainer.tasksRepository.get().size)
    }

    @Test
    fun add_withMissingHouseId_returnsNull() = runTest {
        val createDateTime = Instant.parse("2025-01-01T12:00:00Z")
        val dueDateTime = LocalDateTime.parse("2025-01-02T12:00:00")
        val member = testAppContainer.membersRepository.add("Member 1", createDateTime)!!

        val task = testAppContainer.tasksRepository.add(
            name = "Test Task",
            description = "Test Desc",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.DAY,
            repeatEndDate = null,
            houseId = java.util.UUID.randomUUID().toString(),
            memberId = member.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE
        )

        assertNull(task)
        assertEquals(0, testAppContainer.tasksRepository.get().size)
    }
}
