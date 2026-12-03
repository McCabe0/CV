package com.skill2career.adapter.outbound.agent.prompt

/** Json schema, as maps, written so both providers accept it: every property required, no others allowed. */
internal object Schema {
    val string = mapOf("type" to "string")
    val integer = mapOf("type" to "integer")
    val boolean = mapOf("type" to "boolean")

    fun array(items: Map<String, Any>) = mapOf("type" to "array", "items" to items)

    fun oneOf(values: List<String>) = mapOf("type" to "string", "enum" to values)

    fun obj(vararg properties: Pair<String, Map<String, Any>>): Map<String, Any> =
        mapOf(
            "type" to "object",
            "properties" to properties.toMap(),
            "required" to properties.map { it.first },
            "additionalProperties" to false,
        )

    val cv: Map<String, Any> =
        obj(
            "summary" to string,
            "skills" to array(string),
            "roles" to
                array(obj("title" to string, "company" to string, "dates" to string, "bullets" to array(string))),
            "education" to array(string),
            "projects" to array(string),
            "certifications" to array(string),
            "languages" to array(string),
        )
}
