package cz.cvut.fit.gykas.features.poll.presentation.dto

import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.question.presentation.dto.toDto
import cz.cvut.fit.gykas.features.teacher.presentation.dto.toTeacherResponse

fun Poll.toPollResponse() =
    PollResponse(id, name, from, to, teacher.toTeacherResponse())

fun Poll.toDetailedPollResponse() =
    DetailedPollResponse(
        id,
        name,
        from,
        to,
        this.questions.map { it.toDto() },
        teacher.toTeacherResponse()
    )

fun AnswerValueDto.toDomain(): AnswerValue = when (this) {
    is AnswerValueDto.IntVal -> AnswerValue.IntVal(value = value)
    is AnswerValueDto.StringVal -> AnswerValue.StringVal(value = value)
}

fun AnswerValue.toDto(): AnswerValueDto =
    when (this) {
        is AnswerValue.IntVal -> AnswerValueDto.IntVal(value = value)
        is AnswerValue.StringVal -> AnswerValueDto.StringVal(value = value)
    }

fun Answer.toAnswerResponse(): AnswerResponse =
    AnswerResponse(this.answers.map { it?.toDto() })