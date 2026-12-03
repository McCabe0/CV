package com.skill2career.adapter.outbound.agent.guide

/** What the writer and critic work to: the guide, and an example CV for the target role, if one fits. */
data class Guidance(
    val guide: String,
    /** A strong CV for a similar role, for its style only. None when nothing fits. */
    val example: String?,
)
