package cz.cvut.fit.gykas.features.template.application

import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.normalized
import cz.cvut.fit.gykas.features.question.domain.normalizedText
import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.TemplateRepository
import cz.cvut.fit.gykas.features.template.domain.TemplateScope

sealed interface TemplateWriteResult {
    data class Created(val template: Template) : TemplateWriteResult
    data object Updated : TemplateWriteResult
    data object NotFound : TemplateWriteResult

    /** Bad name, too many or invalid questions. */
    data object Invalid : TemplateWriteResult

    /** Another template in the same scope already has this name. */
    data object DuplicateName : TemplateWriteResult
}

/**
 * Personal and global templates share this logic; the [TemplateScope] keeps them apart.
 * Who may use which scope is decided by the routes.
 */
class TemplateService(private val templateRepository: TemplateRepository) {
    suspend fun findAll(scope: TemplateScope) = templateRepository.findAll(scope)

    suspend fun findById(scope: TemplateScope, id: Int) = templateRepository.findById(scope, id)

    suspend fun delete(scope: TemplateScope, id: Int) = templateRepository.delete(scope, id)

    suspend fun create(
        scope: TemplateScope,
        creatorId: Int,
        name: String,
        questions: List<Question>,
    ): TemplateWriteResult {
        val (normalizedName, normalizedQuestions) = normalize(name, questions)
            ?: return TemplateWriteResult.Invalid

        if (templateRepository.existsByName(scope, normalizedName)) return TemplateWriteResult.DuplicateName

        return TemplateWriteResult.Created(
            templateRepository.create(scope, creatorId, normalizedName, normalizedQuestions)
        )
    }

    /**
     * Never reads the stored questions, so a template whose questions became unreadable
     * can still be repaired by overwriting them. The name check looks only into the
     * caller's own scope, so it reveals nothing about templates outside it.
     */
    suspend fun update(
        scope: TemplateScope,
        id: Int,
        name: String,
        questions: List<Question>,
    ): TemplateWriteResult {
        val (normalizedName, normalizedQuestions) = normalize(name, questions)
            ?: return TemplateWriteResult.Invalid

        if (templateRepository.existsByName(scope, normalizedName, exceptId = id)) {
            return TemplateWriteResult.DuplicateName
        }

        return if (templateRepository.update(scope, id, normalizedName, normalizedQuestions)) {
            TemplateWriteResult.Updated
        } else {
            TemplateWriteResult.NotFound
        }
    }

    private fun normalize(name: String, questions: List<Question>): Pair<String, List<Question>>? {
        val normalizedName = name.normalizedText(Template.MAX_NAME_LENGTH) ?: return null
        if (questions.size > Template.MAX_QUESTIONS) return null
        val normalizedQuestions = questions.normalized() ?: return null
        return normalizedName to normalizedQuestions
    }
}
