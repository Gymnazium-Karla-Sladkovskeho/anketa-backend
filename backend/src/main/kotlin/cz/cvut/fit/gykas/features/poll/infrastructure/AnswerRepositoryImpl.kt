package cz.cvut.fit.gykas.features.poll.infrastructure

import cz.cvut.fit.gykas.core.database.dbQuery
import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.core.pagination.infrastructure.paginate
import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerRepository
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.question.infrastructure.QuestionEntity
import cz.cvut.fit.gykas.features.question.infrastructure.Questions
import cz.cvut.fit.gykas.features.student.infrastructure.StudentEntity
import cz.cvut.fit.gykas.features.student.infrastructure.toDomain
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.innerJoin
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll

class AnswerRepositoryImpl : AnswerRepository {
    override suspend fun create(
        questionId: Int,
        studentId: Int,
        answer: String
    ): AnswerValue = dbQuery {
        AnswerEntity.new {
            student = StudentEntity[studentId]
            question = QuestionEntity[questionId]
            this.answer = answer
        }.toDomain()
    }

    override suspend fun findAllPaginatedOfPoll(
        pollId: Int,
        page: PageRequest
    ): Page<Answer> = dbQuery {
        val paginatedStudentIds = Answers
            .innerJoin(
                otherTable = Questions,
                onColumn = { Answers.question },
                otherColumn = { Questions.id }
            )
            .select(Answers.student)
            .where { Questions.poll eq pollId }
            .withDistinct()
            .paginate(page) {
                this[Answers.student].value
            }

        val answersByStudentId = Answers
            .innerJoin(
                otherTable = Questions,
                onColumn = { Answers.question },
                otherColumn = { Questions.id }
            )
            .select(Answers.columns)
            .where {
                (Questions.poll eq pollId) and (Answers.student inList paginatedStudentIds.payload)
            }
            .orderBy(Questions.id to SortOrder.ASC)
            .map { row ->
                val studentId = row[Answers.student].value
                val answerValue = AnswerEntity.wrapRow(row).toDomain()
                studentId to answerValue
            }
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            )

        val domainAnswers = paginatedStudentIds.payload.map { studentId ->
            Answer(answersByStudentId[studentId].orEmpty())
        }

        Page(
            page.page,
            paginatedStudentIds.totalPages,
            page.size,
            domainAnswers
        )
    }
}