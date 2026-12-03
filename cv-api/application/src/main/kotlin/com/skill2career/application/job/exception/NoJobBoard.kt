package com.skill2career.application.job.exception

import com.skill2career.domain.job.model.SourceType

class NoJobBoard(
    type: SourceType,
) : RuntimeException("no job source reads $type boards")
