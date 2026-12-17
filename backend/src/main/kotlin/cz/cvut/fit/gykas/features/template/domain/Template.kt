package cz.cvut.fit.gykas.features.template.domain

import cz.cvut.fit.gykas.features.question.domain.Question

data class Template(
    val id: Int,
    /** The poll creator who created the template (its owner, for a personal one). */
    val creatorId: Int,
    val name: String,
    val isGlobal: Boolean,
    val questions: List<Question>,
) {
    companion object {
        const val MAX_NAME_LENGTH = 200
        const val MAX_QUESTIONS = 100
    }
}

/** A list item: the template without its questions, which lists never read. */
data class TemplateSummary(val id: Int, val name: String)

/**
 * Which templates an operation may see. Personal and global templates never mix:
 * an id outside the scope behaves as if it did not exist (ADR-0004).
 */
sealed interface TemplateScope {
    /** The personal templates of one poll creator. */
    data class Personal(val ownerId: Int) : TemplateScope

    /** The global templates, shared by all poll creators. */
    data object Global : TemplateScope
}

/** Stored questions that cannot be read back, e.g. edited by hand in the database. */
class UnreadableTemplateException(templateId: Int) :
    IllegalStateException("Template $templateId has unreadable questions")
