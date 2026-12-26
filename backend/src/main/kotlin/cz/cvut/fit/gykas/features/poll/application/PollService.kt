package cz.cvut.fit.gykas.features.poll.application

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import kotlinx.datetime.LocalDate

sealed interface PollWriteResult {
    data class Created(val poll: Poll) : PollWriteResult
    data object Patched : PollWriteResult
    data object NotFound : PollWriteResult
    data object Invalid : PollWriteResult
}

class PollService(private val pollRepository: PollRepository, private val questionRepository: QuestionRepository) {
    suspend fun findPaginated(page: PageRequest): Page<Poll> =
        pollRepository.findPaginated(page)

    suspend fun findPaginatedForStudent(page: PageRequest, studentId: Int): Page<Poll> =
        pollRepository.findPaginatedForStudent(page, studentId)

    suspend fun findAllOfPollCreator(ended: Boolean?, from: LocalDate?, to: LocalDate?, pollCreatorId: Int) =
        pollRepository.findAllOfPollCreator(ended, from, to, pollCreatorId)

    suspend fun findOfPollCreator(id: Int): Poll? =
        pollRepository.findById(id)

    suspend fun create(
        name: String,
        from: LocalDate,
        to: LocalDate,
        studentListId: Int,
        pollCreatorId: Int,
        questions: List<Question>
    ): PollWriteResult {
        if (to <= from) {
            return PollWriteResult.Invalid
        }

        with(pollRepository.create(name.trim(), from, to, studentListId, pollCreatorId)) {
            for (question in questions) {
                questionRepository.create(
                    id,
                    question.name.trim(),
                    question.mandatory,
                    question::class,
                    if (question is Question.Close) question.choices.map { it.name.trim() } else listOf()
                )
            }

            return PollWriteResult.Created(findOfPollCreator(id)!!)
        }
    }

    suspend fun deleteOfPollCreator(id: Int, pollCreatorId: Int) =
        pollRepository.deleteOfPollCreator(id, pollCreatorId)

    suspend fun patchOfPollCreator(
        id: Int,
        name: String?,
        from: LocalDate?,
        to: LocalDate?,
        studentListId: Int?,
        questions: List<Question>?,
        pollCreatorId: Int
    ): PollWriteResult = findOfPollCreator(id)?.let {
        val nextFrom = from ?: it.from
        val nextTo = to ?: it.to

        if (nextTo <= nextFrom) {
            return PollWriteResult.Invalid
        }

        if (!pollRepository.patchOfPollCreator(id, name, from, to, studentListId, pollCreatorId)) {
            return@let PollWriteResult.Invalid
        }

        if (questions != null) {
            for (question in it.questions) {
                require(questionRepository.delete(question.id))
            }

            for (question in questions) {
                questionRepository.create(
                    id,
                    question.name,
                    question.mandatory,
                    question::class,
                    if (question is Question.Close) question.choices.map { it.name.trim() } else listOf()
                )
            }
        }

        PollWriteResult.Patched
    } ?: return PollWriteResult.NotFound
}