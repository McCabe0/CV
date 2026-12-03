package com.skill2career.application.job

import com.skill2career.domain.job.model.CrawlResult
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany
import com.skill2career.domain.job.service.JobMatcher
import java.time.LocalDate

// Hand written fakes of the job ports, for any module's tests.

/** Finds what the real index would, in the order held: active, accepted, mentioning a term. */
class InMemoryJobIndex : JobIndex {
    private val held = mutableListOf<ListedJob>()

    class Search(
        val terms: List<String>,
        val filter: JobFilter,
    )

    val searches = mutableListOf<Search>()

    fun holds(vararg jobs: ListedJob) {
        held += jobs
    }

    class Find(
        val text: String,
        val filter: JobFilter,
        val offset: Int,
        val limit: Int,
    )

    val finds = mutableListOf<Find>()

    override fun search(
        terms: List<String>,
        filter: JobFilter,
        limit: Int,
    ): List<ListedJob> {
        searches += Search(terms.toList(), filter)
        return live(filter)
            .filter { (job) -> terms.any { JobMatcher.mentions(textOf(job), it) } }
            .take(limit)
    }

    /** Like the real index's search: every word typed must be mentioned. */
    override fun find(
        text: String,
        filter: JobFilter,
        offset: Int,
        limit: Int,
    ): FoundJobs {
        finds += Find(text, filter, offset, limit)
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val found = live(filter).filter { (job) -> words.all { JobMatcher.mentions(textOf(job), it) } }
        return FoundJobs(found.drop(offset).take(limit), found.size)
    }

    private fun live(filter: JobFilter) = held.filter { (job) -> job.active && filter.accepts(job.posting) }

    private fun textOf(job: Job) = job.posting.title + "\n" + job.posting.description
}

class InMemoryTrackedCompanyStore(
    vararg companies: TrackedCompany,
) : TrackedCompanyStore {
    private val companies = companies.associateBy { it.id!! }.toMutableMap()
    private var nextId = (this.companies.keys.maxOrNull() ?: 0) + 1

    override fun all(): List<TrackedCompany> = companies.values.sortedBy { it.id }

    override fun find(id: Long): TrackedCompany? = companies[id]

    override fun findByBoard(
        source: SourceType,
        boardToken: String,
    ): TrackedCompany? = companies.values.find { it.source == source && it.boardToken == boardToken }

    override fun save(company: TrackedCompany): TrackedCompany {
        val saved = if (company.id == null) company.copy(id = nextId++) else company
        companies[saved.id!!] = saved
        return saved
    }
}

class InMemoryJobStore : JobStore {
    private val jobs = mutableMapOf<Long, Job>()
    private var nextId = 1L

    /** What the last [saveAll] was given. */
    var lastSaved: List<Job> = emptyList()
        private set

    override fun forCompany(companyId: Long): List<Job> = jobs.values.filter { it.companyId == companyId }.sortedBy { it.id }

    override fun find(id: Long): Job? = jobs[id]

    override fun saveAll(jobs: List<Job>) {
        lastSaved = jobs
        jobs.forEach { job ->
            val saved = if (job.id == null) job.copy(id = nextId++) else job
            this.jobs[saved.id!!] = saved
        }
    }

    override fun liveCounts(): Map<Long, Int> =
        jobs.values
            .filter { it.active }
            .groupingBy { it.companyId }
            .eachCount()
}

class InMemoryCrawlResults : CrawlResults {
    private val recorded = mutableListOf<CrawlResult>()

    override fun record(result: CrawlResult) {
        recorded += result
    }

    override fun latest(): Map<Long, CrawlResult> = recorded.associateBy { it.companyId }
}

class FakeJobSource(
    override val type: SourceType,
) : JobSource {
    private val boards = mutableMapOf<String, List<JobPosting>>()
    private var failing = false
    val fetched = mutableListOf<TrackedCompany>()

    fun lists(
        company: TrackedCompany,
        vararg postings: JobPosting,
    ) {
        boards[company.boardToken] = postings.toList()
    }

    fun fails() {
        failing = true
    }

    override fun fetch(company: TrackedCompany): List<JobPosting> {
        fetched += company
        check(!failing) { "the board is down" }
        return boards[company.boardToken].orEmpty()
    }
}

class RecordingCrawlQueue : CrawlQueue {
    val queued = mutableListOf<Long>()

    override fun queue(company: TrackedCompany) {
        queued += company.id!!
    }
}

class InMemoryCrawlRuns : CrawlRuns {
    private val claimed = mutableSetOf<LocalDate>()

    override fun claim(day: LocalDate): Boolean = claimed.add(day)
}
