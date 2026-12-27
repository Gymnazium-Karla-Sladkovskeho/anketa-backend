package cz.cvut.fit.gykas.features.poll.infrastructure

import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreators
import cz.cvut.fit.gykas.features.question.infrastructure.QuestionEntity
import cz.cvut.fit.gykas.features.question.infrastructure.Questions
import cz.cvut.fit.gykas.features.question.infrastructure.toDomain
import cz.cvut.fit.gykas.features.studentlist.infrastructure.StudentListEntity
import cz.cvut.fit.gykas.features.studentlist.infrastructure.StudentLists
import cz.cvut.fit.gykas.features.teacher.domain.Teacher
import cz.cvut.fit.gykas.features.teacher.infrastructure.toDomain
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.jetbrains.exposed.v1.datetime.date

object Polls : IntIdTable("polls", "id") {
    val pollCreator = reference("poll_creators_id", PollCreators)
    val studentList = reference("student_lists_id", StudentLists)
    val name = text("name")
    val startDate = date("start_date")
    val endDate = date("end_date")
}

class PollEntity(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<PollEntity>(Polls)
    var pollCreator by PollCreatorEntity referencedOn Polls.pollCreator
    var studentList by StudentListEntity referencedOn Polls.studentList
    var name by Polls.name
    var startDate by Polls.startDate
    var endDate by Polls.endDate

    val questions by QuestionEntity referrersOn Questions.poll
}

fun PollEntity.toDomain() = Poll(
    id.value,
    name,
    startDate,
    endDate,
    // Answers are matched to questions by position, so the order must be stable.
    questions.sortedBy { it.id.value }.map { it.toDomain() },
    with(pollCreator) {
        teacher?.toDomain() ?: user.let {
            Teacher(id.value, it.firstName, it.lastName, it.uuid, active = true)
        }
    } // °,...,° evil hack cuz poll creator is not necessarily a teacher, admin is always active
)