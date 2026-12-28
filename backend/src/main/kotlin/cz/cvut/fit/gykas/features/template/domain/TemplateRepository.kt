package cz.cvut.fit.gykas.features.template.domain

import cz.cvut.fit.gykas.features.question.domain.Question

interface TemplateRepository {
    suspend fun findAll(scope: TemplateScope): List<TemplateSummary>

    suspend fun findById(scope: TemplateScope, id: Int): Template?

    suspend fun existsByName(scope: TemplateScope, name: String, exceptId: Int? = null): Boolean

    suspend fun create(scope: TemplateScope, creatorId: Int, name: String, questions: List<Question>): Template

    suspend fun update(scope: TemplateScope, id: Int, name: String, questions: List<Question>): Boolean

    suspend fun delete(scope: TemplateScope, id: Int): Boolean
}
