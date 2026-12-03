package com.skill2career.adapter.outbound.agent.guide

/** The CV guide. From files now; from the database, kept in the admin zone, later. See decisions/agents.md. */
fun interface CvGuide {
    fun forRole(targetRole: String?): Guidance
}
