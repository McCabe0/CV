package com.skill2career.adapter.outbound.jobboard.exception

/** The board does not exist, so retrying will not help: the company's board token is wrong. */
class UnknownJobBoard(
    message: String,
) : RuntimeException(message)
