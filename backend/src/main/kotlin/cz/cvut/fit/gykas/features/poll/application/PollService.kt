package cz.cvut.fit.gykas.features.poll.application

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import cz.cvut.fit.gykas.features.question.domain.normalized
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents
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
    private suspend fun createStudentListDeepCopy(pollCreatorId: Int, studentListId: Int): StudentList? =
        with(
            studentListRepository.findByIdOfPollCreator(pollCreatorId, studentListId)
                ?: return null
        ) {

            studentListRepository.createOfPollCreator(
                pollCreatorId,
                null,
                students.map { it.id }
            )
        }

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

        val deepCopy = createStudentListDeepCopy(pollCreatorId, studentListId) ?: return PollWriteResult.Invalid

        with(
            pollRepository.create(name.trim(), from, to, deepCopy.id, pollCreatorId)
        ) {
            for (question in questions) {
                val normalizedQuestion = question.normalized() ?: return PollWriteResult.Invalid

                questionRepository.create(
                    id,
                    normalizedQuestion.name.trim(),
                    normalizedQuestion.mandatory,
                    normalizedQuestion::class,
                    if (normalizedQuestion is Question.Close) normalizedQuestion.choices.map { it.name.trim() }
                    else listOf()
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

        if (today > it.to) {
            return PollWriteResult.Invalid
        }

        if (today >= it.from) {
            if (name != null || studentListId != null || questions != null) {
                return PollWriteResult.Invalid
            }
            if (to == null || to < today) {
                return PollWriteResult.Invalid
            }
        } else {
            val nextTo = to ?: it.to

            if (nextTo < it.from) {
                return PollWriteResult.Invalid
            }

            if (name?.isBlank() == true) {
                return PollWriteResult.Invalid
            }

            if (questions != null && questions.any { q -> q is Question.Close && q.choices.isEmpty() }) {
                return PollWriteResult.Invalid
            }
        }

        val newStudentListId = studentListId?.let {
            createStudentListDeepCopy(pollCreatorId, it)?.id
                ?: return PollWriteResult.Invalid
        }

        val normQuestions =
            questions?.let { it.normalized() ?: return PollWriteResult.Invalid }

        if (!pollRepository.patchOfPollCreator(id, name?.trim(), to, newStudentListId, pollCreatorId)) {
            return PollWriteResult.NotFound
        }

        if (normQuestions != null) {
            for (question in it.questions) {
                require(questionRepository.delete(question.id))
            }

            for (question in normQuestions) {
                questionRepository.create(
                    id,
                    question.name.trim(),
                    question.mandatory,
                    question::class,
                    if (question is Question.Close) question.choices.map { it.name.trim() }
                    else listOf()
                )
            }
        }

        PollWriteResult.Patched
    } ?: return PollWriteResult.NotFound
}