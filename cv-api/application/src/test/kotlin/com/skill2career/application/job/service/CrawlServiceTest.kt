package com.skill2career.application.job.service

import com.skill2career.application.job.exception.NoJobBoard
import com.skill2career.application.job.exception.TrackedCompanyNotFound
import com.skill2career.application.job.port.outbound.FakeCrawlQueuePort
import com.skill2career.application.job.port.outbound.FakeCrawlResultPort
import com.skill2career.application.job.port.outbound.FakeCrawlRunPort
import com.skill2career.application.job.port.outbound.FakeJobBoardPort
import com.skill2career.application.job.port.outbound.FakeJobPort
import com.skill2career.application.job.port.outbound.FakeTrackedCompanyPort
import com.skill2career.domain.job.model.CrawlOutcome
import com.skill2career.domain.job.model.CrawlResult
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.SourceType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test

class CrawlServiceTest {
    @Nested
    inner class CrawlCompany {
        private val now = Instant.parse("2026-11-23T06:00:00Z")
        private val companies = FakeTrackedCompanyPort(COMPANY)
        private val jobs = FakeJobPort()
        private val greenhouse = FakeJobBoardPort(SourceType.GREENHOUSE)
        private val lever = FakeJobBoardPort(SourceType.LEVER)
        private val results = FakeCrawlResultPort()
        private val crawl =
            CrawlService(
                companies,
                listOf(greenhouse, lever),
                jobs,
                results,
                FakeCrawlRunPort(),
                FakeCrawlQueuePort(),
                Clock.fixed(now, ZoneOffset.UTC),
            )

        @Test
        fun `records what the crawl found, added and closed, for the admin zone`() {
            jobs.saveAll(listOf(job(posting = posting("1"))))
            greenhouse.lists(COMPANY, posting("2"), posting("3"))

            crawl.crawl(COMPANY.id!!)

            assertThat(results.latest()[COMPANY.id]).isEqualTo(CrawlResult(COMPANY.id!!, now, CrawlOutcome.WORKED, 2, 2, 1))
        }

        @Test
        fun `skips a company no longer tracked, so a crawl queued before cannot bring its jobs back`() {
            companies.save(COMPANY.untracked(now))
            greenhouse.lists(COMPANY, posting("1"))

            crawl.crawl(COMPANY.id!!)

            assertThat(greenhouse.fetched).isEmpty()
            assertThat(jobs.forCompany(COMPANY.id!!)).isEmpty()
            assertThat(results.latest()).isEmpty()
        }

        @Test
        fun `saves what the company's own board lists`() {
            greenhouse.lists(COMPANY, posting("1"), posting("2"))

            crawl.crawl(COMPANY.id!!)

            assertThat(jobs.forCompany(COMPANY.id!!).map { it.posting.externalId }).containsExactly("1", "2")
            assertThat(jobs.forCompany(COMPANY.id!!)).allMatch { it.active && it.firstSeenAt == now }
            assertThat(lever.fetched).isEmpty()
        }

        @Test
        fun `marks a job its board no longer lists inactive`() {
            greenhouse.lists(COMPANY, posting("1"), posting("2"))
            crawl.crawl(COMPANY.id!!)
            greenhouse.lists(COMPANY, posting("2"))

            crawl.crawl(COMPANY.id!!)

            assertThat(jobs.forCompany(COMPANY.id!!).filter { it.active }.map { it.posting.externalId }).containsExactly("2")
        }

        @Test
        fun `saves only what changed`() {
            greenhouse.lists(COMPANY, posting("1"), posting("2"))
            crawl.crawl(COMPANY.id!!)
            greenhouse.lists(COMPANY, posting("1"), posting("2", title = "Staff Engineer"))

            crawl.crawl(COMPANY.id!!)

            assertThat(jobs.lastSaved.map { it.posting.title }).containsExactly("Staff Engineer")
        }

        @Test
        fun `leaves the jobs as they were when the board fails, so the crawl can be retried`() {
            greenhouse.lists(COMPANY, posting("1"))
            crawl.crawl(COMPANY.id!!)
            greenhouse.fails()

            assertThatThrownBy { crawl.crawl(COMPANY.id!!) }.isInstanceOf(IllegalStateException::class.java)

            assertThat(jobs.forCompany(COMPANY.id!!)).allMatch { it.active }
        }

        @Test
        fun `a company no longer tracked is not found`() {
            assertThatThrownBy { crawl.crawl(99) }.isInstanceOf(TrackedCompanyNotFound::class.java)
        }

        @Test
        fun `a company whose board has no source cannot be crawled`() {
            val ashby = companies.save(COMPANY.copy(id = null, source = SourceType.ASHBY, boardToken = "ramp"))

            assertThatThrownBy { crawl.crawl(ashby.id!!) }.isInstanceOf(NoJobBoard::class.java)
        }
    }

    @Nested
    inner class ScheduleCrawl {
        private val today = LocalDate.parse("2026-11-23")
        private val companies = FakeTrackedCompanyPort(COMPANY)
        private val runs = FakeCrawlRunPort()
        private val queue = FakeCrawlQueuePort()
        private val schedule = CrawlService(companies, emptyList(), FakeJobPort(), FakeCrawlResultPort(), runs, queue, Clock.systemUTC())

        @Test
        fun `queues one crawl per tracked company, so each board is crawled on its own`() {
            val lever = companies.save(COMPANY.copy(id = null, name = "Spotify", source = SourceType.LEVER, boardToken = "spotify"))

            assertThat(schedule.schedule(today)).isTrue()

            assertThat(queue.queued).containsExactly(COMPANY.id, lever.id)
        }

        @Test
        fun `skips a company an admin no longer tracks`() {
            companies.save(COMPANY.untracked(Instant.parse("2026-11-22T12:00:00Z")))

            schedule.schedule(today)

            assertThat(queue.queued).isEmpty()
        }

        @Test
        fun `crawls once a day, however many workers ask`() {
            schedule.schedule(today)

            assertThat(schedule.schedule(today)).isFalse()

            assertThat(queue.queued).containsExactly(COMPANY.id)
        }

        @Test
        fun `crawls again the next day`() {
            schedule.schedule(today)

            assertThat(schedule.schedule(today.plusDays(1))).isTrue()

            assertThat(queue.queued).containsExactly(COMPANY.id, COMPANY.id)
        }

        @Test
        fun `queues nothing when no company is tracked`() {
            CrawlService(
                FakeTrackedCompanyPort(),
                emptyList(),
                FakeJobPort(),
                FakeCrawlResultPort(),
                runs,
                queue,
                Clock.systemUTC(),
            ).schedule(today)

            assertThat(queue.queued).isEmpty()
        }
    }
}
