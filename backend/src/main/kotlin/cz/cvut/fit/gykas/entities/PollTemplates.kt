package cz.cvut.fit.gykas.entities

import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreators
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass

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
