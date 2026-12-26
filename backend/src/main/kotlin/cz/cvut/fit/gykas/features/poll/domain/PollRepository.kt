package cz.cvut.fit.gykas.features.poll.domain

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.studentlist.domain.ExplicitStudentList
import cz.cvut.fit.gykas.features.teacher.domain.Teacher
import kotlinx.datetime.LocalDate

interface PollRepository {
    suspend fun findPaginated(page: PageRequest): Page<Poll>
    suspend fun findPaginatedForStudent(page: PageRequest, studentId: Int): Page<Poll>
    suspend fun findById(id: Int): Poll?
    suspend fun findByIdOfPollCreator(id: Int, pollCreatorId: Int): Poll?
    suspend fun findAllOfPollCreator(ended: Boolean?,
                                     from: LocalDate?,
                                     to: LocalDate?,
                                     pollCreatorId: Int): Array<Poll>
    suspend fun create(name: String,
                       from: LocalDate,
                       to: LocalDate,
                       studentListId: Int,
                       pollCreatorId: Int): Poll
    suspend fun deleteOfPollCreator(id: Int, pollCreatorId: Int): Boolean
    suspend fun patchOfPollCreator(id: Int,
                                   name: String?,
                                   from: LocalDate?,
                                   to: LocalDate?,
                                   studentListId: Int?,
                                   pollCreatorId: Int): Boolean
}