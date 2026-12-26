package cz.cvut.fit.gykas.features.poll.presentation.dto

import cz.cvut.fit.gykas.features.question.presentation.dto.QuestionDto
import cz.cvut.fit.gykas.features.teacher.presentation.dto.TeacherResponse
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class PollResponse(
    val id: Int,
    val name: String,
    val from: LocalDate,
    val to: LocalDate,
    val teacher: TeacherResponse
)