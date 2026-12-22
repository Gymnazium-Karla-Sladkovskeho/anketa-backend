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
    data object Invalid : TemplateWriteResult
    data object DuplicateName : TemplateWriteResult
}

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
        val input = validate(name, questions) ?: return TemplateWriteResult.Invalid
        if (templateRepository.existsByName(scope, input.name)) return TemplateWriteResult.DuplicateName

        return TemplateWriteResult.Created(templateRepository.create(scope, creatorId, input.name, input.questions))
    }

    suspend fun update(
        scope: TemplateScope,
        id: Int,
        name: String,
        questions: List<Question>,
    ): TemplateWriteResult {
        val input = validate(name, questions) ?: return TemplateWriteResult.Invalid
        if (templateRepository.existsByName(scope, input.name, exceptId = id)) return TemplateWriteResult.DuplicateName

        return if (templateRepository.update(scope, id, input.name, input.questions)) {
            TemplateWriteResult.Updated
        } else {
            TemplateWriteResult.NotFound
        }
    }

    private data class ValidInput(val name: String, val questions: List<Question>)

    private fun validate(name: String, questions: List<Question>): ValidInput? {
        if (questions.size > Template.MAX_QUESTIONS) return null
        return ValidInput(
            name = name.normalizedText(Template.MAX_NAME_LENGTH) ?: return null,
            questions = questions.normalized() ?: return null,
        )
    }
}
