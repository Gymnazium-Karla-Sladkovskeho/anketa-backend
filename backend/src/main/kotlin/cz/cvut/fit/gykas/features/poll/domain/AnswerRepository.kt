package cz.cvut.fit.gykas.features.poll.domain

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest

interface AnswerRepository {
    suspend fun create(questionId: Int, studentId: Int, answer: String): AnswerValue
    suspend fun findAllPaginatedOfPoll(pollId: Int, page: PageRequest): Page<Answer>
    suspend fun findById(questionId: Int, studentId: Int): AnswerValue?
}