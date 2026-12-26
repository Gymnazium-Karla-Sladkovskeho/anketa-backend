package cz.cvut.fit.gykas.features.poll.presentation.dto

import cz.cvut.fit.gykas.features.question.presentation.dto.QuestionDto
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class CreatePollRequest(
    val name: String,
    val from: LocalDate,
    val to: LocalDate,
    val studentList: Int,
    val questions: List<QuestionDto>
)