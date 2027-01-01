package cz.cvut.fit.gykas.features.poll.application

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerRepository
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

sealed interface AnswerWriteResult {
    data class Created(val answer: Answer) : AnswerWriteResult
    data object Invalid : AnswerWriteResult
    data object Conflict : AnswerWriteResult
}

class AnswerService(
    private val answerRepository: AnswerRepository,
    private val questionRepository: QuestionRepository,
    private val pollRepository: PollRepository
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

            is Question.Open -> answer is AnswerValue.StringVal
                    && answer.value.isNotBlank()
                    && answer.value.length < AnswerValue.MAX_OPEN_ANSWER_LENGTH
        }
    }

    /**
     * [answers] are paired with [questionIds] by position, so there must be exactly one for every question;
     * a skipped optional question is an explicit null. Nothing is stored unless all answers are valid.
     */
    suspend fun create(questionIds: List<Int>, answers: List<AnswerValue?>, studentId: Int): AnswerWriteResult {
        if (questionIds.size != answers.size) {
            return AnswerWriteResult.Invalid
        }

        if (questionIds.isEmpty()) {
            return AnswerWriteResult.Invalid
        }

        val inRange = with(
            pollRepository.findByQuestionId(questionIds[0])
                ?: return AnswerWriteResult.Invalid
        ) {
            with(Clock.System.now()) {
                toLocalDateTime(TimeZone.currentSystemDefault()).date
            }.let {
                it in from..to
            }
        }

        if (!inRange) {
            return AnswerWriteResult.Invalid
        }

        val questionToAnswer = questionIds.zip(answers)

        val ok = questionToAnswer.all { (questionId, answer) ->
            val question = questionRepository.findById(questionId) ?: return@all false

            verifyAnswerToQuestion(answer, question)
        }

        if (!ok) {
            return AnswerWriteResult.Invalid
        }

        val noConflict = questionToAnswer.all { (questionId, _) ->
            answerRepository.findById(questionId, studentId) == null
        }

        if (!noConflict) {
            return AnswerWriteResult.Conflict
        }

        return AnswerWriteResult.Created(Answer(questionToAnswer.map { (questionId, answer) ->
            when (answer) {
                null -> null
                is AnswerValue.IntVal -> answerRepository.create(questionId, studentId, answer.value.toString())
                is AnswerValue.StringVal -> answerRepository.create(questionId, studentId, answer.value)
            }
        }))
    }

    suspend fun findAllPaginatedOfPoll(id: Int, page: PageRequest): Page<Answer> =
        answerRepository.findAllPaginatedOfPoll(id, page)
}