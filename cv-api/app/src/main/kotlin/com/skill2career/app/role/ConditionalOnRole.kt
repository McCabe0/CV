package com.skill2career.app.role

import org.springframework.context.annotation.Conditional

/** Loads the bean only in a process that runs [value]. A misspelt `app.roles` fails the start. */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@Conditional(OnRoleCondition::class)
annotation class ConditionalOnRole(
    val value: AppRole,
)
