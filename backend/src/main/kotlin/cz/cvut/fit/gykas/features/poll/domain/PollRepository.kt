package cz.cvut.fit.gykas.features.poll.domain

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import kotlinx.datetime.LocalDate

interface PollRepository {
    suspend fun findAllPaginated(page: PageRequest): Page<Poll>
    suspend fun findAllPaginatedOfTeachers(teacherIds: List<Int>, page: PageRequest): Page<Poll>
    suspend fun findPaginatedOfStudent(page: PageRequest, studentId: Int): Page<Poll>
    suspend fun findByIdOfStudent(id: Int, studentId: Int): Poll?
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
                                   to: LocalDate?,
                                   studentListId: Int?,
                                   pollCreatorId: Int): Boolean
    suspend fun findByQuestionId(questionId: Int): Poll?
}