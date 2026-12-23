package cz.cvut.fit.gykas.features.template.presentation.dto

import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.presentation.dto.QuestionDto
import kotlinx.serialization.Serializable

@Serializable
data class TemplateResponse(val id: Int, val name: String, val questions: List<QuestionDto>)
