package cz.cvut.fit.gykas.features.poll.application

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerRepository
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository

sealed interface AnswerWriteResult {
    data class Created(val answer: Answer) : AnswerWriteResult
    data object Invalid : AnswerWriteResult
}

class AnswerService(
    private val answerRepository: AnswerRepository, private val questionRepository: QuestionRepository
) {
    private fun verifyAnswerToQuestion(answer: AnswerValue?, question: Question): Boolean {
        if (answer == null) {
            return !question.mandatory
        }

        return when (question) {
            is Question.Close -> when (answer) {
                !is AnswerValue.StringVal -> false

                else -> question.choices.map { it.name.trim() }
                    .contains(answer.value.trim())
            }

            is Question.Numeric -> when (answer) {
                !is AnswerValue.IntVal -> false

                else -> answer.value in 1..4
            }

            is Question.Open -> true
        }
    }

    suspend fun create(questionToAnswer: Map<Int, AnswerValue?>, studentId: Int): AnswerWriteResult {
        val list = mutableListOf<AnswerValue>()

        val ok = questionToAnswer.all {
            val question = questionRepository.findById(it.key) ?: return@all false

            verifyAnswerToQuestion(it.value, question)
        }

        if (!ok) {
            return AnswerWriteResult.Invalid
        }

        for ((questionId, answer) in questionToAnswer) {
            if (answer == null) continue

            with(
                when (answer) {
                is AnswerValue.IntVal -> answerRepository.create(questionId, studentId, answer.value.toString())

                is AnswerValue.StringVal -> answerRepository.create(questionId, studentId, answer.value).let {
                    when (it) {
                        is AnswerValue.IntVal -> AnswerValue.StringVal(it.value.toString())
                        is AnswerValue.StringVal -> it
                    } // this is here cuz if student writes number to open question, this fucks up
                }
            }) {
                list.add(this)
            }
        }

        return AnswerWriteResult.Created(Answer(list))
    }

    suspend fun findAllPaginatedOfPoll(id: Int, page: PageRequest): Page<Answer> =
        answerRepository.findAllPaginatedOfPoll(id, page)
}