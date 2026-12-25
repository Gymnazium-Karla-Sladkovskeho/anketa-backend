package cz.cvut.fit.gykas.features.studentlist.infrastructure

import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreators
import cz.cvut.fit.gykas.features.student.domain.Student
import cz.cvut.fit.gykas.features.student.infrastructure.StudentEntity
import cz.cvut.fit.gykas.features.student.infrastructure.toDomain
import cz.cvut.fit.gykas.features.studentlist.domain.ExplicitStudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass

object StudentLists : IntIdTable("student_lists", "id") {
    val pollCreator = reference("poll_creators_id", PollCreators, onDelete = ReferenceOption.CASCADE)
    val name = text("name").nullable()
}

class StudentListEntity(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<StudentListEntity>(StudentLists)
    var pollCreator by PollCreatorEntity referencedOn StudentLists.pollCreator
    var name by StudentLists.name
}

fun StudentListEntity.toDomain(): StudentList = StudentList(id.value, name)

fun StudentListEntity.toDomain(students: List<StudentEntity>): StudentListWithStudents =
    StudentListWithStudents(id.value, name, students.map { it.toDomain() })

fun StudentListEntity.toDomainExplicit(): ExplicitStudentList {
    require(name != null)
    return ExplicitStudentList(id.value, name!!)
}
