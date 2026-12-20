package com.ramitsuri.repository.local

import com.ramitsuri.models.ActiveStatus
import com.ramitsuri.models.RepeatUnit
import com.ramitsuri.testutils.BaseNeedsDatabaseTest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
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

    @Test
    fun add_withSameClientRequestIdDifferentMember_throwsIllegalArgumentException() = runTest {
        val createDateTime = Instant.parse("2025-01-01T12:00:00Z")
        val dueDateTime = LocalDateTime.parse("2025-01-02T12:00:00")
        val member1 = testAppContainer.membersRepository.add("Member 1", createDateTime)!!
        val member2 = testAppContainer.membersRepository.add("Member 2", createDateTime)!!
        val house = testAppContainer.housesRepository.add("House 1", member1.id, createDateTime, ActiveStatus.ACTIVE)!!

        val task1 = testAppContainer.tasksRepository.add(
            name = "Member 1 Task",
            description = "Desc",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.DAY,
            repeatEndDate = null,
            houseId = house.id,
            memberId = member1.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE,
            clientRequestId = "shared_req_id"
        )
        assertNotNull(task1)

        try {
            testAppContainer.tasksRepository.add(
                name = "Member 2 Task",
                description = "Desc",
                dueDate = dueDateTime,
                repeatValue = 1,
                repeatUnit = RepeatUnit.DAY,
                repeatEndDate = null,
                houseId = house.id,
                memberId = member2.id,
                rotateMember = false,
                createdDate = createDateTime,
                status = ActiveStatus.ACTIVE,
                clientRequestId = "shared_req_id"
            )
            fail("Expected IllegalArgumentException for mismatched memberId")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
        assertEquals(1, testAppContainer.tasksRepository.get().size)
    }

    @Test
    fun add_withSameClientRequestIdConcurrently_returnsSingleTaskWithoutError() = runTest {
        val createDateTime = Instant.parse("2025-01-01T12:00:00Z")
        val dueDateTime = LocalDateTime.parse("2025-01-02T12:00:00")
        val member = testAppContainer.membersRepository.add("Member 1", createDateTime)!!
        val house = testAppContainer.housesRepository.add("House 1", member.id, createDateTime, ActiveStatus.ACTIVE)!!

        val results = (1..5).map {
            async {
                testAppContainer.tasksRepository.add(
                    name = "Concurrent Task",
                    description = "Desc",
                    dueDate = dueDateTime,
                    repeatValue = 1,
                    repeatUnit = RepeatUnit.DAY,
                    repeatEndDate = null,
                    houseId = house.id,
                    memberId = member.id,
                    rotateMember = false,
                    createdDate = createDateTime,
                    status = ActiveStatus.ACTIVE,
                    clientRequestId = "concurrent_req_id"
                )
            }
        }.awaitAll()

        val firstId = results.first()?.id
        assertNotNull(firstId)
        assertEquals(5, results.count { it?.id == firstId })
        assertEquals(1, testAppContainer.tasksRepository.get().size)
    }
}
