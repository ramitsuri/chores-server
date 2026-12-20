package com.ramitsuri.repository.local

import com.ramitsuri.models.ActiveStatus
import com.ramitsuri.models.CreateType
import com.ramitsuri.models.ProgressStatus
import com.ramitsuri.models.RepeatUnit
import com.ramitsuri.models.TaskAssignmentDto
import com.ramitsuri.repository.interfaces.TaskAssignmentFilter
import com.ramitsuri.repository.interfaces.TaskAssignmentInsert
import com.ramitsuri.testutils.BaseNeedsDatabaseTest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

class LocalTaskAssignmentsRepositoryTest : BaseNeedsDatabaseTest() {
    private var dueDateTime = LocalDateTime.parse("2023-09-20T12:00:00")

    private lateinit var repository: LocalTaskAssignmentsRepository

    @Test
    fun getMostRecentForTask() = runTest {
        setup()

        val taskT1 = testAppContainer.tasksRepository.get().first { it.name == "T1" }
        val mostRecentTaskAssignment = testAppContainer.taskAssignmentsRepository.getMostRecentForTask(taskT1.id)
        assertNotNull(mostRecentTaskAssignment!!)
        assertEquals(dueDateTime.plusMinutes(3), mostRecentTaskAssignment.dueDateTime)

        val taskT2 = testAppContainer.tasksRepository.get().first { it.name == "T2" }
        assertNull(testAppContainer.taskAssignmentsRepository.getMostRecentForTask(taskT2.id))
    }

    @Test
    fun testTransferTaskAssignmentToOtherMember() = runTest {
        val createDateTime = Instant.parse("2023-09-30T12:00:00Z")
        repository = testAppContainer.taskAssignmentsRepository

        val m1 = testAppContainer.membersRepository.add("M1", createDateTime)!!
        val m2 = testAppContainer.membersRepository.add("M2", createDateTime)!!
        val h1 = testAppContainer.housesRepository.add("H1", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
        testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h1.id)
        testAppContainer.memberAssignmentsRepository.add(memberId = m2.id, houseId = h1.id)

        val t1 = testAppContainer.tasksRepository.add(
            name = "T1",
            description = "T1",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.HOUR,
            repeatEndDate = null,
            houseId = h1.id,
            memberId = m1.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE
        )!!

        testAppContainer.taskAssignmentsRepository.add(
            listOf(
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO,
                    progressStatusDateTime = createDateTime,
                    taskId = t1.id,
                    memberId = m1.id,
                    dueDateTime = t1.dueDateTime,
                    createdDateTime = createDateTime,
                    createType = CreateType.AUTO
                )
            )
        )

        val initialAssignment = repository.get(
            TaskAssignmentFilter(
                memberId = m1.id,
                onlyActiveAndPausedHouse = false
            )
        ).first()

        assertEquals(m1.id, initialAssignment.member.id)

        // Transfer assignment to M2
        val dto = TaskAssignmentDto(
            id = initialAssignment.id,
            progressStatus = ProgressStatus.TODO.key,
            shouldTransfer = true
        )
        repository.edit(listOf(dto), m1.id)

        val transferredAssignment = repository.get(listOf(initialAssignment.id)).first()
        assertEquals(m2.id, transferredAssignment.member.id)
    }

    @Test
    fun testEditReturnsOnlyUpdatedIds() = runTest {
        val createDateTime = Instant.parse("2023-09-30T12:00:00Z")
        repository = testAppContainer.taskAssignmentsRepository

        val m1 = testAppContainer.membersRepository.add("M1", createDateTime)!!
        val h1 = testAppContainer.housesRepository.add("H1", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
        testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h1.id)

        val t1 = testAppContainer.tasksRepository.add(
            name = "T1",
            description = "T1",
            dueDate = dueDateTime,
            repeatValue = 1,
            repeatUnit = RepeatUnit.HOUR,
            repeatEndDate = null,
            houseId = h1.id,
            memberId = m1.id,
            rotateMember = false,
            createdDate = createDateTime,
            status = ActiveStatus.ACTIVE
        )!!

        testAppContainer.taskAssignmentsRepository.add(
            listOf(
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO,
                    progressStatusDateTime = createDateTime,
                    taskId = t1.id,
                    memberId = m1.id,
                    dueDateTime = t1.dueDateTime,
                    createdDateTime = createDateTime,
                    createType = CreateType.AUTO
                )
            )
        )

        val validAssignment = repository.get(
            TaskAssignmentFilter(memberId = m1.id, onlyActiveAndPausedHouse = false)
        ).first()

        val nonExistentId = UUID.randomUUID().toString()

        val validDto = TaskAssignmentDto(
            id = validAssignment.id,
            progressStatus = ProgressStatus.DONE.key,
            progressStatusDate = createDateTime
        )
        val nonExistentDto = TaskAssignmentDto(
            id = nonExistentId,
            progressStatus = ProgressStatus.DONE.key,
            progressStatusDate = createDateTime
        )

        val updatedIds = repository.edit(listOf(validDto, nonExistentDto), m1.id)

        assertEquals(listOf(validAssignment.id), updatedIds)
    }

    @Test
    fun testEditOwnExcludesOtherMemberAssignmentId() = runTest {
        val createDateTime = Instant.parse("2023-09-30T12:00:00Z")
        repository = testAppContainer.taskAssignmentsRepository

        val m1 = testAppContainer.membersRepository.add("M1", createDateTime)!!
        val m2 = testAppContainer.membersRepository.add("M2", createDateTime)!!
        val h1 = testAppContainer.housesRepository.add("H1", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
        testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h1.id)
        testAppContainer.memberAssignmentsRepository.add(memberId = m2.id, houseId = h1.id)

        val t1 = testAppContainer.tasksRepository.add(
            name = "T1", description = "T1", dueDate = dueDateTime, repeatValue = 1,
            repeatUnit = RepeatUnit.HOUR, repeatEndDate = null, houseId = h1.id, memberId = m1.id,
            rotateMember = false, createdDate = createDateTime, status = ActiveStatus.ACTIVE
        )!!

        testAppContainer.taskAssignmentsRepository.add(
            listOf(
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO, progressStatusDateTime = createDateTime,
                    taskId = t1.id, memberId = m1.id, dueDateTime = t1.dueDateTime,
                    createdDateTime = createDateTime, createType = CreateType.AUTO
                ),
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO, progressStatusDateTime = createDateTime,
                    taskId = t1.id, memberId = m2.id, dueDateTime = t1.dueDateTime,
                    createdDateTime = createDateTime, createType = CreateType.AUTO
                )
            )
        )

        val m1Assignment = repository.get(TaskAssignmentFilter(memberId = m1.id, onlyActiveAndPausedHouse = false)).first()
        val m2Assignment = repository.get(TaskAssignmentFilter(memberId = m2.id, onlyActiveAndPausedHouse = false)).first()

        val dto1 = TaskAssignmentDto(id = m1Assignment.id, progressStatus = ProgressStatus.DONE.key, progressStatusDate = createDateTime)
        val dto2 = TaskAssignmentDto(id = m2Assignment.id, progressStatus = ProgressStatus.DONE.key, progressStatusDate = createDateTime)

        val updatedIds = repository.editOwn(listOf(dto1, dto2), requesterMemberId = m1.id)

        assertEquals(listOf(m1Assignment.id), updatedIds)
    }

    @Test
    fun testEditForHouseExcludesOtherHouseAssignmentId() = runTest {
        val createDateTime = Instant.parse("2023-09-30T12:00:00Z")
        repository = testAppContainer.taskAssignmentsRepository

        val m1 = testAppContainer.membersRepository.add("M1", createDateTime)!!
        val h1 = testAppContainer.housesRepository.add("H1", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
        val h2 = testAppContainer.housesRepository.add("H2", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
        testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h1.id)
        testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h2.id)

        val t1 = testAppContainer.tasksRepository.add(
            name = "T1", description = "T1", dueDate = dueDateTime, repeatValue = 1,
            repeatUnit = RepeatUnit.HOUR, repeatEndDate = null, houseId = h1.id, memberId = m1.id,
            rotateMember = false, createdDate = createDateTime, status = ActiveStatus.ACTIVE
        )!!
        val t2 = testAppContainer.tasksRepository.add(
            name = "T2", description = "T2", dueDate = dueDateTime, repeatValue = 1,
            repeatUnit = RepeatUnit.HOUR, repeatEndDate = null, houseId = h2.id, memberId = m1.id,
            rotateMember = false, createdDate = createDateTime, status = ActiveStatus.ACTIVE
        )!!

        testAppContainer.taskAssignmentsRepository.add(
            listOf(
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO, progressStatusDateTime = createDateTime,
                    taskId = t1.id, memberId = m1.id, dueDateTime = t1.dueDateTime,
                    createdDateTime = createDateTime, createType = CreateType.AUTO
                ),
                TaskAssignmentInsert(
                    progressStatus = ProgressStatus.TODO, progressStatusDateTime = createDateTime,
                    taskId = t2.id, memberId = m1.id, dueDateTime = t2.dueDateTime,
                    createdDateTime = createDateTime, createType = CreateType.AUTO
                )
            )
        )

        val h1Assignment = repository.getForHouse(TaskAssignmentFilter(onlyActiveAndPausedHouse = false), houseIds = listOf(h1.id)).first()
        val h2Assignment = repository.getForHouse(TaskAssignmentFilter(onlyActiveAndPausedHouse = false), houseIds = listOf(h2.id)).first()

        val dto1 = TaskAssignmentDto(id = h1Assignment.id, progressStatus = ProgressStatus.DONE.key, progressStatusDate = createDateTime)
        val dto2 = TaskAssignmentDto(id = h2Assignment.id, progressStatus = ProgressStatus.DONE.key, progressStatusDate = createDateTime)

        val updatedIds = repository.editForHouse(listOf(dto1, dto2), houseIds = listOf(h1.id), requesterMemberId = m1.id)

        assertEquals(listOf(h1Assignment.id), updatedIds)
    }

    private fun setup() {
        val createDateTime = Instant.parse("2023-09-30T12:00:00Z")
        repository = testAppContainer.taskAssignmentsRepository
        runBlocking {
            val m1 = testAppContainer.membersRepository.add("M1", createDateTime)!!
            val h1 = testAppContainer.housesRepository.add("H1", m1.id, createDateTime, ActiveStatus.ACTIVE)!!
            testAppContainer.memberAssignmentsRepository.add(memberId = m1.id, houseId = h1.id)

            val t1 = testAppContainer.tasksRepository.add(
                name = "T1",
                description = "T1",
                dueDate = dueDateTime,
                repeatValue = 1,
                repeatUnit = RepeatUnit.HOUR,
                repeatEndDate = null,
                houseId = h1.id,
                memberId = m1.id,
                rotateMember = false,
                createdDate = createDateTime,
                status = ActiveStatus.ACTIVE
            )!!
            testAppContainer.taskAssignmentsRepository.add(
                listOf(
                    TaskAssignmentInsert(
                        progressStatus = ProgressStatus.TODO,
                        progressStatusDateTime = createDateTime,
                        taskId = t1.id,
                        memberId = m1.id,
                        dueDateTime = t1.dueDateTime.plusMinutes(1),
                        createdDateTime = createDateTime,
                        createType = CreateType.AUTO
                    ),
                    TaskAssignmentInsert(
                        progressStatus = ProgressStatus.TODO,
                        progressStatusDateTime = createDateTime,
                        taskId = t1.id,
                        memberId = m1.id,
                        dueDateTime = t1.dueDateTime.plusMinutes(2),
                        createdDateTime = createDateTime,
                        createType = CreateType.AUTO
                    ),
                    TaskAssignmentInsert(
                        progressStatus = ProgressStatus.TODO,
                        progressStatusDateTime = createDateTime,
                        taskId = t1.id,
                        memberId = m1.id,
                        dueDateTime = t1.dueDateTime.plusMinutes(3),
                        createdDateTime = createDateTime,
                        createType = CreateType.AUTO
                    )
                )
            )

            // No assignments for t2
            testAppContainer.tasksRepository.add(
                name = "T2",
                description = "T2",
                dueDate = dueDateTime,
                repeatValue = 1,
                repeatUnit = RepeatUnit.HOUR,
                repeatEndDate = null,
                houseId = h1.id,
                memberId = m1.id,
                rotateMember = false,
                createdDate = createDateTime,
                status = ActiveStatus.ACTIVE
            )!!
        }
    }
}