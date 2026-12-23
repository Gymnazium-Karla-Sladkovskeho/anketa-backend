package cz.cvut.fit.gykas.features.template.infrastructure

import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreators
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.UnreadableTemplateException
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.slf4j.LoggerFactory

object PollTemplates : IntIdTable("poll_templates", "id") {
    val pollCreator = reference("poll_creators_id", PollCreators, onDelete = ReferenceOption.CASCADE)
    val name = text("name")
    val isGlobal = bool("is_global")
    val questions = text("questions").default("[]")
}

class PollTemplateEntity(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<PollTemplateEntity>(PollTemplates)
    var pollCreator by PollCreatorEntity referencedOn PollTemplates.pollCreator
    var name by PollTemplates.name
    var isGlobal by PollTemplates.isGlobal
    var questions by PollTemplates.questions
}

private val log = LoggerFactory.getLogger(PollTemplateEntity::class.java)

private val questionsJson = Json { ignoreUnknownKeys = true }

internal fun encodeQuestions(questions: List<Question>): String = questionsJson.encodeToString(questions)

fun PollTemplateEntity.toDomain(): Template {
    val questions = try {
        questionsJson.decodeFromString<List<Question>>(questions)
    } catch (e: IllegalArgumentException) { // includes SerializationException
        log.error("Template {} has unreadable questions ({})", id.value, e.javaClass.simpleName)
        throw UnreadableTemplateException(id.value)
    }

    return Template(
        id = id.value,
        creatorId = readValues[PollTemplates.pollCreator].value,
        name = name,
        isGlobal = isGlobal,
        questions = questions,
    )
}
