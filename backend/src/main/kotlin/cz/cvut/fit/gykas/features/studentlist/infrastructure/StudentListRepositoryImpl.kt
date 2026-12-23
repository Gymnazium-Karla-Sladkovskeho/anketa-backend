package cz.cvut.fit.gykas.features.studentlist.infrastructure

import cz.cvut.fit.gykas.core.database.dbQuery
import cz.cvut.fit.gykas.features.poll.infrastructure.Polls
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.student.infrastructure.StudentEntity
import cz.cvut.fit.gykas.features.student.infrastructure.Students
import cz.cvut.fit.gykas.features.studentlist.domain.ExplicitStudentList
import cz.cvut.fit.gykas.features.studentlist.domain.DeleteStudentListResult
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select

class StudentListRepositoryImpl : StudentListRepository {
    override suspend fun findAllOfPollCreator(pollCreatorId: Int): Array<ExplicitStudentList> = dbQuery {
        StudentListEntity.find {
            (StudentLists.pollCreator eq pollCreatorId) and
                    (StudentLists.name neq null)
        }.map { it.toDomainExplicit() }.toTypedArray()
    }

    override suspend fun findByNameOfPollCreator(
        pollCreatorId: Int, name: String
    ): StudentList? = dbQuery {
        StudentListEntity.find { (StudentLists.pollCreator eq pollCreatorId) and (StudentLists.name eq name) }.firstOrNull()
            ?.toDomain()
    }

    override suspend fun findByIdOfPollCreator(
        pollCreatorId: Int, id: Int
    ): StudentListWithStudents? = dbQuery {
        StudentListEntity.find { (StudentLists.pollCreator eq pollCreatorId) and (StudentLists.id eq id) }
            .firstOrNull()?.let {
                val studentIds = StudentListsStudents.select(StudentListsStudents.studentId)
                    .where { StudentListsStudents.studentList eq id }
                    .map { row -> row[StudentListsStudents.studentId] }
                it.toDomain(StudentEntity.find { Students.id inList studentIds }.toList())
            }
    }

    override suspend fun createOfPollCreator(
        pollCreatorId: Int, name: String?, studentIds: List<Int>
    ): StudentList = dbQuery {
        StudentListEntity.new {
            this.name = name
            this.pollCreator = PollCreatorEntity[pollCreatorId]
        }.also {
            for (i in studentIds) {
                StudentListsStudents.insert { row ->
                    row[studentList] = it.id
                    row[studentId] = i
                }
            }
        }.toDomain()
    }

    override suspend fun updateOfPollCreator(
        pollCreatorId: Int, id: Int, name: String?, studentIds: List<Int>?
    ): StudentList? = dbQuery {
        val studentList = StudentListEntity
            .find { (StudentLists.pollCreator eq pollCreatorId) and (StudentLists.id eq id) }
            .firstOrNull()?.apply {
                if (name != null)
                    this.name = name
            }

        studentList ?: return@dbQuery null

        if (studentIds != null) {
            StudentListsStudents.deleteWhere { StudentListsStudents.studentList eq id }
            for (student in studentIds) {
                StudentListsStudents.insert { row ->
                    row[StudentListsStudents.studentId] = student
                    row[StudentListsStudents.studentList] = studentList.id
                }
            }
        }

        studentList.refresh(flush = true)
        studentList.toDomain()
    }

    override suspend fun deleteOfPollCreator(pollCreatorId: Int, id: Int): DeleteStudentListResult = dbQuery {
        val list = StudentListEntity
            .find { (StudentLists.pollCreator eq pollCreatorId) and (StudentLists.id eq id) }
            .firstOrNull() ?: return@dbQuery DeleteStudentListResult.NOT_FOUND

        if (!Polls.select(Polls.id).where { Polls.studentList eq id }.empty()) {
            return@dbQuery DeleteStudentListResult.IN_USE
        }

        StudentListsStudents.deleteWhere { StudentListsStudents.studentList eq id }
        list.delete()

        DeleteStudentListResult.DELETED
    }
}