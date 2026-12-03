package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.job.entity.JobEntity
import com.skill2career.adapter.outbound.persistence.job.mapper.JobEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.TrackedCompanyRepository
import com.skill2career.application.job.model.FoundJobs
import com.skill2career.application.job.port.outbound.JobIndexPort
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.job.model.Workplace
import jakarta.persistence.EntityManager
import jakarta.persistence.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/**
 * The [JobIndexPort] port, on postgres full text search (`jobs.search`, V7). A skill search takes each term as
 * a phrase, any of them matching, so "Spring Boot" is not found in "Spring cleaning, then boot camp". What
 * a candidate types is read as a web search engine would, by websearch_to_tsquery, which takes any text
 * without failing. Either way the text is only ever bound as a value: it is never read as sql.
 */
@Repository
@Transactional(readOnly = true)
class JobIndexPersistenceAdapter(
    private val entities: EntityManager,
    private val companies: TrackedCompanyRepository,
) : JobIndexPort {
    override fun search(
        terms: List<String>,
        filter: JobFilter,
        limit: Int,
    ): List<ListedJob> {
        val query = query(terms) ?: return emptyList()
        val sql =
            """
            SELECT j.* FROM {h-schema}jobs j
            WHERE ${conditions(filter)}
            ORDER BY $BEST_FIRST
            LIMIT :limit
            """.trimIndent()

        val found =
            entities
                .createNativeQuery(sql, JobEntity::class.java)
                .bind(query, filter)
                .setParameter("limit", limit)
                .resultList
                .filterIsInstance<JobEntity>()
        return listed(found)
    }

    override fun find(
        text: String,
        filter: JobFilter,
        offset: Int,
        limit: Int,
    ): FoundJobs {
        val page =
            """
            SELECT j.* FROM {h-schema}jobs j
            WHERE ${conditions(filter)}
            ORDER BY $BEST_FIRST
            LIMIT :limit OFFSET :offset
            """.trimIndent()
        val count = "SELECT count(*) FROM {h-schema}jobs j WHERE ${conditions(filter)}"

        val found =
            entities
                .createNativeQuery(page, JobEntity::class.java)
                .bind(text, filter)
                .setParameter("limit", limit)
                .setParameter("offset", offset)
                .resultList
                .filterIsInstance<JobEntity>()
        val total = (entities.createNativeQuery(count).bind(text, filter).singleResult as Number).toInt()
        return FoundJobs(listed(found), total)
    }

    /** The live jobs the filter accepts that match :query, a websearch query. */
    private fun conditions(filter: JobFilter): String =
        listOfNotNull(
            "j.inactive_since IS NULL",
            "j.search @@ websearch_to_tsquery('simple', :query)",
            "j.workplace = :remote".takeIf { filter.remoteOnly },
            // strpos, not like, so a % or _ in the place is taken as written.
            "strpos(lower(j.location), lower(:place)) > 0".takeIf { filter.place != null },
        ).joinToString(" AND ")

    private fun Query.bind(
        query: String,
        filter: JobFilter,
    ): Query =
        setParameter("query", query)
            .apply { if (filter.remoteOnly) setParameter("remote", Workplace.REMOTE.name) }
            .apply { filter.place?.let { setParameter("place", it) } }

    private fun listed(found: List<JobEntity>): List<ListedJob> {
        val names = companies.findAllById(found.map { it.companyId }.toSet()).associate { it.id to it.name }
        return found.map { ListedJob(JobEntityMapper.toDomain(it), names.getValue(it.companyId)) }
    }

    /**
     * The terms as one websearch query: each a quoted phrase, joined by or. Quotes are taken out of a term
     * first, so it cannot end its phrase early; any other syntax inside a phrase is only punctuation.
     */
    private fun query(terms: List<String>): String? =
        terms
            .map { it.replace("\"", " ").trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { return null }
            .joinToString(" or ") { "\"$it\"" }

    private companion object {
        /** The best text match first, then the newest; the id settles a tie, so a page is always the same. */
        const val BEST_FIRST = "ts_rank(j.search, websearch_to_tsquery('simple', :query)) DESC, j.first_seen_at DESC, j.id"
    }
}
