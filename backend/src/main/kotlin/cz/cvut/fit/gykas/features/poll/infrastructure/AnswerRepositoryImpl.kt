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
import cz.cvut.fit.gykas.features.student.infrastructure.Students
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.CompositeID
import org.jetbrains.exposed.v1.core.dao.id.EntityID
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
        val questionEntity = QuestionEntity[questionId]

        AnswerEntity.new {
            student = StudentEntity[studentId]
            question = questionEntity
            this.answer = answer
        }

        toAnswerValue(answer, questionEntity)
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

        val questions = QuestionEntity.find { Questions.poll eq pollId }.sortedBy { it.id.value }

        // Read from rows, not entities: the entity id contains only the question, so the entity cache
        // would return one student's answer for all students.
        val answers = Answers
            .selectAll()
            .where {
                (Answers.question inList questions.map { it.id }) and
                        (Answers.student inList paginatedStudentIds.payload)
            }
            .associate { row ->
                (row[Answers.student].value to row[Answers.question].value) to row[Answers.answer]
            }

        val domainAnswers = paginatedStudentIds.payload.map { studentId ->
            Answer(questions.map {
                answers[studentId to it.id.value]?.let { text -> toAnswerValue(text, it) }
            })
        }

        Page(
            page.page,
            paginatedStudentIds.totalPages,
            page.size,
            domainAnswers
        )
    }

    override suspend fun findById(
        questionId: Int,
        studentId: Int
    ): AnswerValue? = dbQuery {
        with(AnswerEntity.find {
            (Answers.question eq questionId) and (Answers.student eq studentId)
        }.firstOrNull() ?: return@dbQuery null) {
            toAnswerValue(answer, question)
        }
    }
}