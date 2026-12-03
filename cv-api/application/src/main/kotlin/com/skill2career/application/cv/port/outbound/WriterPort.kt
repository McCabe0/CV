package com.skill2career.application.cv.port.outbound

import com.skill2career.application.cv.model.Brief
import com.skill2career.domain.cv.model.Cv

/** Drafts the CV. After the first round, from the critic's last review too. */
fun interface WriterPort {
    fun write(brief: Brief): Cv
}
