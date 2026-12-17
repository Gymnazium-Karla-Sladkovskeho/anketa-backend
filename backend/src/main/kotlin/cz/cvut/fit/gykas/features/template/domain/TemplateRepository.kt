package cz.cvut.fit.gykas.features.template.domain

import cz.cvut.fit.gykas.features.question.domain.Question

interface TemplateRepository {
    /** Summaries only: a list must keep working even if one template's questions are unreadable. */
    suspend fun findAll(scope: TemplateScope): List<TemplateSummary>

    /** @throws UnreadableTemplateException when the stored questions cannot be decoded. */
    suspend fun findById(scope: TemplateScope, id: Int): Template?

    /** Whether a template in [scope] has [name], compared case-insensitively; [exceptId] is skipped. */
    suspend fun existsByName(scope: TemplateScope, name: String, exceptId: Int? = null): Boolean

    /** For [TemplateScope.Personal] the owner is the creator; [creatorId] matters for global ones. */
    suspend fun create(scope: TemplateScope, creatorId: Int, name: String, questions: List<Question>): Template

    /** Overwrites name and questions without reading the old ones; `false` when [id] is not in [scope]. */
    suspend fun update(scope: TemplateScope, id: Int, name: String, questions: List<Question>): Boolean

    /** Returns `false` when no template with [id] exists in [scope]. */
    suspend fun delete(scope: TemplateScope, id: Int): Boolean
}
