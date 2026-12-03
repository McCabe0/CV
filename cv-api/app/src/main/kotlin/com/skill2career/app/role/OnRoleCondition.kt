package com.skill2career.app.role

import org.springframework.context.annotation.Condition
import org.springframework.context.annotation.ConditionContext
import org.springframework.core.type.AnnotatedTypeMetadata

class OnRoleCondition : Condition {
    override fun matches(
        context: ConditionContext,
        metadata: AnnotatedTypeMetadata,
    ): Boolean {
        val role = metadata.getAnnotationAttributes(ConditionalOnRole::class.java.name)!!["value"] as AppRole
        val roles = AppRoles.parse(context.environment.getRequiredProperty(AppRoles.PROPERTY))
        return roles.runs(role)
    }
}
