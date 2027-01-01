package cz.cvut.fit.gykas.features.poll.infrastructure

import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.infrastructure.QuestionEntity
import cz.cvut.fit.gykas.features.question.infrastructure.Questions
import cz.cvut.fit.gykas.features.question.infrastructure.mapToDomainType
import cz.cvut.fit.gykas.features.student.infrastructure.StudentEntity
import cz.cvut.fit.gykas.features.student.infrastructure.Students
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.CompositeIdTable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.dao.CompositeEntity
import org.jetbrains.exposed.v1.core.dao.id.CompositeID
import org.jetbrains.exposed.v1.dao.CompositeEntityClass

object Answers : CompositeIdTable("answers") {
    var question = integer("id").entityId().references(Questions.id, onDelete = ReferenceOption.CASCADE)
    var student = reference("students_id", Students, onDelete = ReferenceOption.CASCADE)
    var answer = text("answer")
    override val primaryKey = PrimaryKey(question, student)
}

class AnswerEntity(id: EntityID<CompositeID>) : CompositeEntity(id) {
    companion object : CompositeEntityClass<AnswerEntity>(Answers)
    var question by QuestionEntity referencedOn Answers.question
    var student by StudentEntity referencedOn Answers.student
    var answer by Answers.answer
}

/** The stored [text] of an answer to [question] as a value of the type given by the question. */
fun toAnswerValue(text: String, question: QuestionEntity): AnswerValue =
    when (mapToDomainType(question.type)) {
        Question.Numeric::class -> AnswerValue.IntVal(text.toInt())
        else -> AnswerValue.StringVal(text)
    }