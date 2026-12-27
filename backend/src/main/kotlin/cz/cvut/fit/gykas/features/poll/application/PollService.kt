package cz.cvut.fit.gykas.features.poll.application

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

sealed interface PollWriteResult {
    data class Created(val poll: Poll) : PollWriteResult
    data object Patched : PollWriteResult
    data object NotFound : PollWriteResult
    data object Invalid : PollWriteResult
}

class PollService(
    private val pollRepository: PollRepository,
    private val questionRepository: QuestionRepository,
    private val studentListRepository: StudentListRepository
) {
    suspend fun findAllPaginatedOfTeachers(teacherIds: List<Int>?, page: PageRequest): Page<Poll> =
        if (teacherIds == null) pollRepository.findAllPaginated(page)
        else pollRepository.findAllPaginatedOfTeachers(teacherIds, page)

    suspend fun findById(id: Int): Poll? =
        pollRepository.findById(id)

    suspend fun findAllPaginatedOfStudent(page: PageRequest, studentId: Int): Page<Poll> =
        pollRepository.findPaginatedOfStudent(page, studentId)

    suspend fun findByIdOfStudent(id: Int, studentId: Int) =
        pollRepository.findByIdOfStudent(id, studentId)

    suspend fun findAllOfPollCreator(ended: Boolean?, from: LocalDate?, to: LocalDate?, pollCreatorId: Int) =
        pollRepository.findAllOfPollCreator(ended, from, to, pollCreatorId)

    suspend fun findByIdOfPollCreator(id: Int, pollCreatorId: Int) =
        pollRepository.findByIdOfPollCreator(id, pollCreatorId)

    suspend fun create(
        name: String,
        from: LocalDate,
        to: LocalDate,
        studentListId: Int,
        pollCreatorId: Int,
        questions: List<Question>
    ): PollWriteResult {
        if (name.isBlank() || to < from) {
            return PollWriteResult.Invalid
        }

        if (questions.any { it is Question.Close && it.choices.isEmpty() }) {
            return PollWriteResult.Invalid
        }

        if (studentListRepository.findByIdOfPollCreator(pollCreatorId, studentListId) == null) {
            return PollWriteResult.Invalid
        }

        with(
            pollRepository.create(name.trim(), from, to, studentListId, pollCreatorId)
        ) {
            for (question in questions) {
                questionRepository.create(
                    id,
                    question.name.trim(),
                    question.mandatory,
                    question::class,
                    if (question is Question.Close) question.choices.map { it.name.trim() } else listOf()
                )
            }

            return PollWriteResult.Created(findById(id)!!)
        }
    }

    suspend fun deleteOfPollCreator(id: Int, pollCreatorId: Int) =
        pollRepository.deleteOfPollCreator(id, pollCreatorId)

    suspend fun patchOfPollCreator(
        id: Int,
        name: String?,
        to: LocalDate?,
        studentListId: Int?,
        questions: List<Question>?,
        pollCreatorId: Int
    ): PollWriteResult = findByIdOfPollCreator(id, pollCreatorId)?.let {
        val today = with(Clock.System.now()) {
            toLocalDateTime(TimeZone.currentSystemDefault()).date
        }

        val nextFrom = it.from
        val nextTo = to ?: it.to

        if (today >= nextFrom) {
            return PollWriteResult.Invalid
        }

        if (nextTo < nextFrom) {
            return PollWriteResult.Invalid
        }

        if (name?.isBlank() == true) {
            return PollWriteResult.Invalid
        }

        if (!pollRepository.patchOfPollCreator(id, name?.trim(), to, studentListId, pollCreatorId)) {
            return PollWriteResult.NotFound
        }

        if (questions != null) {
            for (question in it.questions) {
                require(questionRepository.delete(question.id))
            }

            for (question in questions) {
                questionRepository.create(
                    id,
                    question.name.trim(),
                    question.mandatory,
                    question::class,
                    if (question is Question.Close) question.choices.map { it.name.trim() } else listOf()
                )
            }
        }

        PollWriteResult.Patched
    } ?: return PollWriteResult.NotFound
}