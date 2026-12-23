package cz.cvut.fit.gykas.features.question.presentation.dto

import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question

fun Question.toDto(): QuestionDto = when (this) {
    is Question.Open -> QuestionDto.Open(name = name, mandatory = mandatory)
    is Question.Close -> QuestionDto.Close(
        name = name,
        choices = choices.map { it.toDto() },
        mandatory = mandatory
    )
    is Question.Numeric -> QuestionDto.Numeric(name = name, mandatory = mandatory)
}

fun Choice.toDto(): ChoiceDto = ChoiceDto(name)

fun QuestionDto.toDomain(): Question = when (this) {
    is QuestionDto.Open -> Question.Open(name = name, mandatory = mandatory)
    is QuestionDto.Close -> Question.Close(
        name = name,
        choices = choices.map { it.toDomain() },
        mandatory = mandatory
    )
    is QuestionDto.Numeric -> Question.Numeric(name = name, mandatory = mandatory)
}

fun ChoiceDto.toDomain(): Choice = Choice(name)
