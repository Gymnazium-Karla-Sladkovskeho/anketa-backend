package cz.cvut.fit.gykas.features.question.infrastructure

import cz.cvut.fit.gykas.features.poll.infrastructure.PollEntity
import cz.cvut.fit.gykas.features.poll.infrastructure.Polls
import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.jetbrains.exposed.v1.jdbc.selectAll

object Questions : IntIdTable("questions", "id") {
    val poll = reference("polls_id", Polls, onDelete = ReferenceOption.CASCADE)
    val title = text("title")
    val isMandatory = bool("is_mandatory")
    val type = integer("type")
}

class QuestionEntity(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<QuestionEntity>(Questions)
    var poll by PollEntity.Companion referencedOn Questions.poll
    var title by Questions.title
    var isMandatory by Questions.isMandatory
    var type by Questions.type
}

// Read from rows, not entities: the entity id contains only the question, so the entity cache
// would return the same option for every row of a question.
private fun findChoices(questionId: Int): List<Choice> =
    CloseQuestionOptions.selectAll()
        .where { CloseQuestionOptions.question eq questionId }
        .map { Choice(it[CloseQuestionOptions.text]) }

fun QuestionEntity.toDomain() = when (mapToDomainType(this.type)) {
    Question.Open::class -> Question.Open(id.value, title, isMandatory)
    Question.Close::class -> Question.Close(id.value,
        title,
        findChoices(id.value),
        isMandatory)
    Question.Numeric::class -> Question.Numeric(id.value, title, isMandatory)
    else -> throw IllegalArgumentException("Question type $type is not supported")
}