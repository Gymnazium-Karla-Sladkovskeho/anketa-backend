package cz.cvut.fit.gykas.features.question.infrastructure

import cz.cvut.fit.gykas.core.database.dbQuery
import cz.cvut.fit.gykas.features.poll.infrastructure.PollEntity
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import cz.cvut.fit.gykas.features.student.infrastructure.StudentEntity
import org.jetbrains.exposed.v1.core.dao.id.CompositeID
import org.jetbrains.exposed.v1.dao.flushCache
import org.jetbrains.exposed.v1.jdbc.insert
import kotlin.reflect.KClass

class QuestionRepositoryImpl : QuestionRepository {
    override suspend fun findById(id: Int): Question? = dbQuery {
        QuestionEntity.findById(id)?.toDomain()
    }

    override suspend fun create(
        pollId: Int,
        name: String,
        isMandatory: Boolean,
        type: KClass<out Question>,
        choices: List<String>
    ): Question = dbQuery {
        QuestionEntity.new {
            this.title = name
            this.isMandatory = isMandatory
            this.type = mapToInfraType(type)
            this.poll = PollEntity[pollId]
        }.also { quest ->
            quest.flush()
            for (choice in choices) {
                CloseQuestionOptions.insert {
                    it[text] = CloseQuestionOptions.text.columnType.valueFromDB(choice)!!
                    it[question] = quest.id
                }
            }
        }.toDomain()
    }

    override suspend fun delete(questionId: Int) = dbQuery {
        QuestionEntity.findById(questionId)?.also { it.delete() } != null
    }
}