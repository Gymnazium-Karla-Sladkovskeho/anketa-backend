package cz.cvut.fit.gykas.features.poll.domain

import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.teacher.domain.Teacher
import kotlinx.datetime.LocalDate

data class Poll(
    val id: Int,
    val name: String,
    val from: LocalDate,
    val to: LocalDate,
    val questions: List<Question>,
    val teacher: Teacher
)