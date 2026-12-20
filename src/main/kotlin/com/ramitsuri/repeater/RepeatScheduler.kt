package com.ramitsuri.repeater

import com.ramitsuri.events.Event
import com.ramitsuri.events.EventService
import com.ramitsuri.extensions.Loggable
import com.ramitsuri.repository.interfaces.RunTimeLogsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.Exception
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

class RepeatScheduler(
    private val config: RepeatSchedulerConfig,
    private val taskRepeater: TaskRepeater,
    private val runTimeLogRepository: RunTimeLogsRepository,
    private val clock: Clock,
    private val coroutineScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val eventService: EventService,
) : Loggable {
    override val log = logger()

    private val running = AtomicBoolean(false)
    private val resetRequestInProgress = AtomicBoolean(false)
    private val needsImmediateRun = AtomicBoolean(false)
    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun start() {
        coroutineScope.launch(ioDispatcher) {
            eventService.events.filter { it is Event.TaskNeedsAssignments }.collect {
                resetLastRunTime()
            }
        }
        coroutineScope.launch(ioDispatcher) {
            run()
        }
    }

    private suspend fun resetLastRunTime() {
        log.info("Resetting last run time")
        if (!resetRequestInProgress.compareAndSet(false, true)) {
            log.info("TaskRepeater reset request already in progress, ignoring")
            return
        }
        needsImmediateRun.set(true)
        runTimeLogRepository.add(INSTANT_MIN.toJavaInstant())
        wakeChannel.trySend(Unit)
        resetRequestInProgress.set(false)
    }

    private suspend fun run() {
        log.info("Scheduling TaskRepeater with RepeatType: ${config.repeatDuration}}")
        if (!running.compareAndSet(false, true)) {
            log.info("TaskRepeater already running, exiting")
            return
        }
        while (true) {
            try {
                val now = clock.now()
                val lastRunTime = runTimeLogRepository.get()?.toKotlinInstant() ?: INSTANT_MIN
                val durationSinceLastRun = now - lastRunTime
                if (durationSinceLastRun > config.repeatDuration) {
                    needsImmediateRun.set(false)
                    taskRepeater.add(ZonedDateTime.ofInstant(now.toJavaInstant(), config.zoneId), config.zoneId)
                    if (!needsImmediateRun.get()) {
                        runTimeLogRepository.add(now.toJavaInstant())
                    }
                }
            } catch (e: Exception) {
                log.severe("Run failed: ${e.message}")
            }
            withTimeoutOrNull(1.minutes) { wakeChannel.receive() }
        }
    }

    companion object {
        // 2021-01-01 00:00:00 UTC
        private val INSTANT_MIN: Instant = Instant.fromEpochMilliseconds(1609459200000)
    }
}

data class RepeatSchedulerConfig(
    val repeatDuration: Duration,
    val zoneId: ZoneId
) {
    companion object {
        fun ofOneHour(zoneId: ZoneId = ZoneId.of("UTC")): RepeatSchedulerConfig {
            return RepeatSchedulerConfig(
                repeatDuration = 1.hours,
                zoneId = zoneId
            )
        }

        fun ofOneMinute(zoneId: ZoneId = ZoneId.of("UTC")): RepeatSchedulerConfig {
            return RepeatSchedulerConfig(
                repeatDuration = 1.minutes,
                zoneId = zoneId
            )
        }
    }
}
