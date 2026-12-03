package com.skill2career.adapter.inbound.messaging

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.skill2career.adapter.common.messaging.message.FitMessage
import com.skill2career.adapter.inbound.messaging.processed.ProcessedEventEntity
import com.skill2career.adapter.inbound.messaging.processed.ProcessedEventRepository
import com.skill2career.application.job.port.inbound.GiveUpOnFitSummaryUseCase
import com.skill2career.application.job.port.inbound.WriteFitSummaryUseCase
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.slf4j.LoggerFactory
import java.util.UUID
import kotlin.test.Test

class FitWorkListenerTest {
    private val write = mock<WriteFitSummaryUseCase>()
    private val processed = mock<ProcessedEventRepository>()
    private val giveUp = mock<GiveUpOnFitSummaryUseCase>()
    private val listener = FitWorkListener(write, processed, giveUp)

    private val event = UUID.randomUUID()
    private val message = FitMessage(event, 42).write()

    private val logged =
        ListAppender<ILoggingEvent>().apply {
            start()
            (LoggerFactory.getLogger(FitWorkListener::class.java) as Logger).addAppender(this)
        }

    @AfterEach
    fun stopListening() {
        (LoggerFactory.getLogger(FitWorkListener::class.java) as Logger).detachAppender(logged)
    }

    @Test
    fun `writes the summary the message names, then records the event as handled`() {
        whenever(write.write(42)) doReturn FitSummary(id = 42, ownerId = OWNER, jobId = 7).written("It fits.")

        listener.onWork(message)

        verify(write).write(42)
        verify(processed).save(any<ProcessedEventEntity>())
    }

    @Test
    fun `logs what became of the summary`() {
        whenever(write.write(42)) doReturn FitSummary(id = 42, ownerId = OWNER, jobId = 7).written("It fits.")

        listener.onWork(message)

        val info = logged.list.single()
        assertThat(info.level).isEqualTo(Level.INFO)
        assertThat(info.formattedMessage).contains("Fit summary 42", "job 7", "READY")
    }

    @Test
    fun `skips an event it has already handled, as kafka can deliver one twice`() {
        whenever(processed.existsById(event)) doReturn true

        listener.onWork(message)

        verify(write, never()).write(any())
    }

    @Test
    fun `records nothing and logs why when the writing fails, so the retry does it again`() {
        whenever(write.write(42)) doThrow IllegalStateException("Gemini could not be used: 503")

        assertThatThrownBy { listener.onWork(message) }.hasMessage("Gemini could not be used: 503")

        verify(processed, never()).save(any<ProcessedEventEntity>())
        assertThat(logged.list.single().formattedMessage).contains("summary 42", "503", "retried")
    }

    @Test
    fun `gives the summary up once its work is parked, so the candidate can ask again`() {
        listener.parked(message)

        verify(giveUp).giveUp(42)
        assertThat(logged.list.single().level).isEqualTo(Level.ERROR)
    }
}
