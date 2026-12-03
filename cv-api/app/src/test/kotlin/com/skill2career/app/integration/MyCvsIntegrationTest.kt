package com.skill2career.app.integration

import com.skill2career.application.cv.port.outbound.CvRequestPort
import org.springframework.beans.factory.annotation.Autowired
import tools.jackson.databind.json.JsonMapper
import kotlin.test.Test

/**
 * A candidate's own CVs, as they see them: listed newest first, and deleted once finished. Only the api
 * role runs here, so nothing moves a request on; the test finishes one through the store.
 */
class MyCvsIntegrationTest : KeycloakIntegrationBase() {
    @Autowired
    lateinit var requests: CvRequestPort

    private val json = JsonMapper.builder().build()

    private val profile =
        mapOf("name" to "Casey", "skills" to listOf("Kotlin"), "experience" to "Payments.", "education" to "BSc")

    private fun askForCv(): Long {
        val body =
            post("/cv-requests", CANDIDATE)
                .expectStatus()
                .isAccepted
                .expectBody(String::class.java)
                .returnResult()
                .responseBody!!
        return json.readTree(body).path("id").asLong()
    }

    @Test
    fun `a candidate lists their CVs, newest first, and deletes one once it has finished`() {
        put("/profile", profile, CANDIDATE).expectStatus().isOk
        val older = askForCv()
        val newer = askForCv()

        get("/cv-requests", CANDIDATE)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[0].id")
            .isEqualTo(newer)
            .jsonPath("$[0].status")
            .isEqualTo("REQUESTED")
            .jsonPath("$[1].id")
            .isEqualTo(older)

        delete("/cv-requests/$older", CANDIDATE).expectStatus().isEqualTo(409)

        requests.save(requests.find(older)!!.failed("Given up on, for this test"))
        delete("/cv-requests/$older", CANDIDATE_OTHER).expectStatus().isNotFound
        delete("/cv-requests/$older", CANDIDATE).expectStatus().isNoContent

        get("/cv-requests/$older", CANDIDATE).expectStatus().isNotFound
        get("/cv-requests", CANDIDATE)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[?(@.id == $older)]")
            .doesNotExist()
    }

    @Test
    fun `a candidate never sees another's CVs in their list`() {
        put("/profile", profile, CANDIDATE).expectStatus().isOk
        val theirs = askForCv()

        get("/cv-requests", CANDIDATE_OTHER)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$[?(@.id == $theirs)]")
            .doesNotExist()
    }
}
