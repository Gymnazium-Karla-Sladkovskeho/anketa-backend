package cz.cvut.fit.gykas.features.template.infrastructure

import cz.cvut.fit.gykas.core.database.dbQuery
import cz.cvut.fit.gykas.entities.PollTemplateEntity
import cz.cvut.fit.gykas.entities.PollTemplates
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.TemplateRepository
import cz.cvut.fit.gykas.features.template.domain.TemplateScope
import cz.cvut.fit.gykas.features.template.domain.TemplateSummary
import cz.cvut.fit.gykas.features.template.domain.UnreadableTemplateException
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.stringParam
import org.jetbrains.exposed.v1.jdbc.select
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger(TemplateRepositoryImpl::class.java)

private val questionsJson = Json { ignoreUnknownKeys = true }

private fun encodeQuestions(questions: List<Question>): String = questionsJson.encodeToString(questions)

private fun PollTemplateEntity.toDomain(): Template {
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

private fun TemplateScope.condition(): Op<Boolean> = when (this) {
    is TemplateScope.Personal ->
        (PollTemplates.isGlobal eq false) and (PollTemplates.pollCreator eq ownerId)
    TemplateScope.Global -> PollTemplates.isGlobal eq true
}

class TemplateRepositoryImpl : TemplateRepository {
    private fun findEntity(scope: TemplateScope, id: Int): PollTemplateEntity? =
        PollTemplateEntity.find { (PollTemplates.id eq id) and scope.condition() }.firstOrNull()

    override suspend fun findAll(scope: TemplateScope): List<TemplateSummary> = dbQuery {
        PollTemplates.select(PollTemplates.id, PollTemplates.name)
            .where { scope.condition() }
            .orderBy(PollTemplates.id to SortOrder.ASC)
            .map { TemplateSummary(it[PollTemplates.id].value, it[PollTemplates.name]) }
    }

    override suspend fun findById(scope: TemplateScope, id: Int): Template? = dbQuery {
        findEntity(scope, id)?.toDomain()
    }

    override suspend fun existsByName(scope: TemplateScope, name: String, exceptId: Int?): Boolean = dbQuery {
        // PostgreSQL lowers both sides: Kotlin's lowercase() differs for some letters (İ, Σ).
        val sameName = scope.condition() and (PollTemplates.name.lowerCase() eq stringParam(name).lowerCase())
        val condition = if (exceptId == null) sameName else sameName and (PollTemplates.id neq exceptId)

        !PollTemplates.select(PollTemplates.id).where { condition }.limit(1).empty()
    }

    override suspend fun create(
        scope: TemplateScope,
        creatorId: Int,
        name: String,
        questions: List<Question>,
    ): Template = dbQuery {
        val isGlobal = scope == TemplateScope.Global
        val entity = PollTemplateEntity.new {
            pollCreator = PollCreatorEntity[creatorId]
            this.name = name
            this.isGlobal = isGlobal
            this.questions = encodeQuestions(questions)
        }
        Template(entity.id.value, creatorId, name, isGlobal, questions)
    }

    override suspend fun update(scope: TemplateScope, id: Int, name: String, questions: List<Question>): Boolean =
        dbQuery {
            val entity = findEntity(scope, id) ?: return@dbQuery false
            entity.name = name
            entity.questions = encodeQuestions(questions)
            true
        }

    override suspend fun delete(scope: TemplateScope, id: Int): Boolean = dbQuery {
        findEntity(scope, id)?.also { it.delete() } != null
    }
}
