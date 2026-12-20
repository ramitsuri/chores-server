package com.ramitsuri.repository.access

import com.ramitsuri.data.LocalDateTimeConverter
import com.ramitsuri.models.Access
import com.ramitsuri.models.ActiveStatus
import com.ramitsuri.models.AddEditTaskDto
import com.ramitsuri.models.AddEditTaskResultDto
import com.ramitsuri.models.FailedTaskRequestDto
import com.ramitsuri.models.Member
import com.ramitsuri.models.MemberAssignment
import com.ramitsuri.models.RepeatUnit
import com.ramitsuri.models.Task
import com.ramitsuri.repository.interfaces.MemberAssignmentsRepository
import com.ramitsuri.repository.interfaces.MembersRepository
import com.ramitsuri.repository.interfaces.TasksRepository
import com.ramitsuri.repository.interfaces.TasksTaskAssignmentsRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaskAccessControllerTest {

    private val memberAssignmentsRepository: MemberAssignmentsRepository = mockk()
    private val tasksRepository: TasksRepository = mockk()
    private val tasksTaskAssignmentsRepository: TasksTaskAssignmentsRepository = mockk()
    private val localDateTimeConverter = LocalDateTimeConverter()
    private val membersRepository: MembersRepository = mockk()

    private lateinit var controller: TaskAccessController

    private val memberId = "member1"
    private val houseId = "house1"

    @Before
    fun setUp() {
        controller = TaskAccessController(
            memberAssignmentsRepository,
            tasksRepository,
            tasksTaskAssignmentsRepository,
            localDateTimeConverter,
            membersRepository
        )

        val member = Member(id = memberId, name = "Member 1", createdDate = Instant.now(), access = Access.READ_HOUSE_WRITE_HOUSE)
        coEvery { membersRepository.get(memberId) } returns member
        coEvery { membersRepository.getAccess(memberId) } returns Access.READ_HOUSE_WRITE_HOUSE
        val memberAssignment = MemberAssignment(id = "assign1", member = member, houseId = houseId)
        coEvery { memberAssignmentsRepository.getForMember(memberId) } returns listOf(memberAssignment)
    }

    @Test
    fun addOrEdit_shouldReturnSuccessfulClientRequestIdsForAddAndEdit() = runBlocking {
        val addDto = AddEditTaskDto.Add(
            name = "New Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_add"
        )

        val createdTask = Task(
            id = "task1",
            name = "New Task",
            description = "Desc",
            dueDateTime = LocalDateTime.now(),
            repeatValue = 0,
            repeatUnit = RepeatUnit.NONE,
            repeatEndDateTime = null,
            houseId = houseId,
            memberId = memberId,
            rotateMember = false,
            createdDate = Instant.now(),
            status = ActiveStatus.ACTIVE
        )

        val existingTask = Task(
            id = "task2",
            name = "Existing Task",
            description = "Old Desc",
            dueDateTime = LocalDateTime.now(),
            repeatValue = 0,
            repeatUnit = RepeatUnit.NONE,
            repeatEndDateTime = null,
            houseId = houseId,
            memberId = memberId,
            rotateMember = false,
            createdDate = Instant.now(),
            status = ActiveStatus.ACTIVE
        )

        coEvery {
            tasksRepository.add(
                name = "New Task",
                description = "Desc",
                dueDate = any(),
                repeatValue = 0,
                repeatUnit = RepeatUnit.NONE,
                repeatEndDate = null,
                houseId = houseId,
                memberId = memberId,
                rotateMember = false,
                createdDate = any(),
                status = ActiveStatus.ACTIVE,
                clientRequestId = "req_add"
            )
        } returns createdTask

        coEvery { tasksRepository.get(any<String>()) } returns existingTask

        val editDto = AddEditTaskDto.Edit(
            taskId = "task2",
            name = "Updated Task Name",
            clientRequestId = "req_edit",
            dueDateTime = "2025-01-02T10:00:00"
        )

        coEvery {
            tasksTaskAssignmentsRepository.edit(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                anyNullable(),
                any(),
                any()
            )
        } returns true

        val results = controller.addOrEdit(memberId, listOf(addDto, editDto))

        assertEquals(
            AddEditTaskResultDto(
                successfulRequestIds = listOf("req_add", "req_edit"),
                deleteTaskAssignmentsTaskIds = listOf("task2"),
                tasks = listOf(createdTask, existingTask)
            ),
            results
        )
    }

    @Test
    fun addOrEdit_shouldExcludeFailedEditRequest() = runBlocking {
        coEvery { tasksRepository.get("nonExistent") } returns null

        val editDto = AddEditTaskDto.Edit(
            taskId = "nonExistent",
            name = "Updated Task",
            clientRequestId = "req_edit_failed"
        )

        val results = controller.addOrEdit(memberId, listOf(editDto))

        assertEquals(
            AddEditTaskResultDto(
                successfulRequestIds = emptyList(),
                deleteTaskAssignmentsTaskIds = emptyList(),
                tasks = emptyList(),
                failedRequests = listOf(
                    FailedTaskRequestDto(
                        clientRequestId = "req_edit_failed",
                        reason = "not_found",
                        retryable = false
                    )
                )
            ),
            results
        )
    }

    @Test
    fun addOrEdit_badItemsLandInFailedRequestsWithNonRetryable_andSubsequentValidItemsSucceed() = runBlocking {
        val createdTask = Task(
            id = "valid_task",
            name = "Valid Task",
            description = "Valid Desc",
            dueDateTime = LocalDateTime.now(),
            repeatValue = 0,
            repeatUnit = RepeatUnit.NONE,
            repeatEndDateTime = null,
            houseId = houseId,
            memberId = memberId,
            rotateMember = false,
            createdDate = Instant.now(),
            status = ActiveStatus.ACTIVE
        )

        coEvery {
            tasksRepository.add(
                name = "Valid Task",
                description = "Valid Desc",
                dueDate = any(),
                repeatValue = 0,
                repeatUnit = RepeatUnit.NONE,
                repeatEndDate = null,
                houseId = houseId,
                memberId = memberId,
                rotateMember = false,
                createdDate = any(),
                status = ActiveStatus.ACTIVE,
                clientRequestId = "req_valid"
            )
        } returns createdTask

        val nameTooLongDto = AddEditTaskDto.Add(
            name = "a".repeat(51),
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_name_too_long"
        )

        val descTooLongDto = AddEditTaskDto.Add(
            name = "Task",
            description = "b".repeat(251),
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_desc_too_long"
        )

        val repeatValueZeroDto = AddEditTaskDto.Add(
            name = "Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            repeatUnit = RepeatUnit.DAY.key,
            repeatValue = 0,
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_repeat_value_zero"
        )

        val malformedDateDto = AddEditTaskDto.Add(
            name = "Task",
            description = "Desc",
            dueDateTime = "invalid-date",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_malformed_date"
        )

        val unauthorizedAddDto = AddEditTaskDto.Add(
            name = "Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = "unauthorized_house",
            memberId = memberId,
            clientRequestId = "req_unauthorized"
        )

        val validAddDto = AddEditTaskDto.Add(
            name = "Valid Task",
            description = "Valid Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_valid"
        )

        coEvery {
            tasksRepository.add(
                name = "Task",
                description = "Desc",
                dueDate = any(),
                repeatValue = 0,
                repeatUnit = RepeatUnit.NONE,
                repeatEndDate = null,
                houseId = "unauthorized_house",
                memberId = memberId,
                rotateMember = false,
                createdDate = any(),
                status = ActiveStatus.ACTIVE,
                clientRequestId = "req_unauthorized"
            )
        } returns null

        val results = controller.addOrEdit(
            memberId,
            listOf(
                nameTooLongDto,
                descTooLongDto,
                repeatValueZeroDto,
                malformedDateDto,
                unauthorizedAddDto,
                validAddDto
            )
        )

        assertEquals(listOf("req_valid"), results.successfulRequestIds)
        assertEquals(1, results.tasks.size)
        assertEquals("valid_task", results.tasks.first().id)

        val failedIds = results.failedRequests.map { it.clientRequestId }
        assertTrue(failedIds.contains("req_name_too_long"))
        assertTrue(failedIds.contains("req_desc_too_long"))
        assertTrue(failedIds.contains("req_repeat_value_zero"))
        assertTrue(failedIds.contains("req_malformed_date"))
        assertTrue(failedIds.contains("req_unauthorized"))

        results.failedRequests.forEach { failed ->
            assertFalse(failed.retryable)
        }
    }

    @Test
    fun addOrEdit_transientExceptionOnOneItemLandsInFailedRequestsWithRetryable_andSubsequentValidItemsSucceed() = runBlocking {
        val validTask = Task(
            id = "valid_task_2",
            name = "Valid Task 2",
            description = "Valid Desc 2",
            dueDateTime = LocalDateTime.now(),
            repeatValue = 0,
            repeatUnit = RepeatUnit.NONE,
            repeatEndDateTime = null,
            houseId = houseId,
            memberId = memberId,
            rotateMember = false,
            createdDate = Instant.now(),
            status = ActiveStatus.ACTIVE
        )

        val transientAddDto = AddEditTaskDto.Add(
            name = "Transient Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_transient_error"
        )

        val validAddDto = AddEditTaskDto.Add(
            name = "Valid Task 2",
            description = "Valid Desc 2",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "req_valid_2"
        )

        coEvery {
            tasksRepository.add(
                name = "Transient Task",
                description = "Desc",
                dueDate = any(),
                repeatValue = 0,
                repeatUnit = RepeatUnit.NONE,
                repeatEndDate = null,
                houseId = houseId,
                memberId = memberId,
                rotateMember = false,
                createdDate = any(),
                status = ActiveStatus.ACTIVE,
                clientRequestId = "req_transient_error"
            )
        } throws RuntimeException("DB Connection Timeout")

        coEvery {
            tasksRepository.add(
                name = "Valid Task 2",
                description = "Valid Desc 2",
                dueDate = any(),
                repeatValue = 0,
                repeatUnit = RepeatUnit.NONE,
                repeatEndDate = null,
                houseId = houseId,
                memberId = memberId,
                rotateMember = false,
                createdDate = any(),
                status = ActiveStatus.ACTIVE,
                clientRequestId = "req_valid_2"
            )
        } returns validTask

        val results = controller.addOrEdit(memberId, listOf(transientAddDto, validAddDto))

        assertEquals(listOf("req_valid_2"), results.successfulRequestIds)
        assertEquals(1, results.tasks.size)
        assertEquals("valid_task_2", results.tasks.first().id)

        assertEquals(1, results.failedRequests.size)
        val failed = results.failedRequests.first()
        assertEquals("req_transient_error", failed.clientRequestId)
        assertEquals("internal_error", failed.reason)
        assertTrue(failed.retryable)
    }

    @Test
    fun testAddOrEdit_addWithBlankOrOversizedClientRequestId_failsNonRetryable() = runBlocking {
        val blankIdDto = AddEditTaskDto.Add(
            name = "Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "   "
        )
        val tooLongIdDto = AddEditTaskDto.Add(
            name = "Task",
            description = "Desc",
            dueDateTime = "2025-01-01T10:00:00",
            houseId = houseId,
            memberId = memberId,
            clientRequestId = "a".repeat(101)
        )

        val results = controller.addOrEdit(memberId, listOf(blankIdDto, tooLongIdDto))

        assertTrue(results.successfulRequestIds.isEmpty())
        assertEquals(2, results.failedRequests.size)
        assertTrue(results.failedRequests.all { it.reason == "invalid_input" && !it.retryable })
    }
}
