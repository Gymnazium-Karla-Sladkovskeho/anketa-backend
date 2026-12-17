package cz.cvut.fit.gykas.features.template.presentation.dto

import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.TemplateSummary
import kotlinx.serialization.Serializable

/**
 * Body of POST and PUT, for personal and global templates alike. `questions` is required,
 * so a PUT that sends only a new name cannot silently wipe the questions.
 */
@Serializable
data class TemplateRequest(val name: String, val questions: List<Question>)

@Serializable
data class TemplateResponse(val id: Int, val name: String, val questions: List<Question>)

/** List item and POST response: the template without its questions. */
@Serializable
data class TemplateSummaryResponse(val id: Int, val name: String)

fun Template.toTemplateResponse() = TemplateResponse(id, name, questions)

fun Template.toTemplateSummaryResponse() = TemplateSummaryResponse(id, name)

fun TemplateSummary.toTemplateSummaryResponse() = TemplateSummaryResponse(id, name)
