package cz.cvut.fit.gykas.features.poll.infrastructure

import cz.cvut.fit.gykas.core.database.dbQuery
import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.core.pagination.infrastructure.paginate
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.pollcreator.infrastructure.PollCreatorEntity
import cz.cvut.fit.gykas.features.question.infrastructure.Questions
import cz.cvut.fit.gykas.features.studentlist.infrastructure.StudentListEntity
import cz.cvut.fit.gykas.features.studentlist.infrastructure.StudentListsStudents
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.innerJoin
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.time.Clock

class PollRepositoryImpl : PollRepository {
    private val filterByPollCreator: (Int) -> Op<Boolean> = { cr -> Polls.pollCreator eq cr }

    override suspend fun findAllPaginated(page: PageRequest): Page<Poll> = dbQuery {
        Polls.selectAll().paginate(page) {
            PollEntity.wrapRow(this).toDomain()
        }
    }

    override suspend fun findAllPaginatedOfTeachers(
        teacherIds: List<Int>,
        page: PageRequest
    ): Page<Poll> = dbQuery {
        Polls.selectAll()
            .where { Polls.pollCreator inList teacherIds }
            .paginate(page) {
            PollEntity.wrapRow(this).toDomain()
        }
    }

    override suspend fun findPaginatedOfStudent(
        page: PageRequest,
        studentId: Int
    ): Page<Poll> = dbQuery {
        Polls.innerJoin(
            otherTable = StudentListsStudents,
            onColumn = { Polls.studentList },
            otherColumn = { StudentListsStudents.studentList }
        ).select(Polls.columns)
            .where { StudentListsStudents.studentId eq studentId }
            .paginate(page) {
                PollEntity.wrapRow(this).toDomain()
            }
    }

    override suspend fun findByIdOfStudent(id: Int, studentId: Int) = dbQuery {
        Polls.innerJoin(
            otherTable = StudentListsStudents,
            onColumn = { Polls.studentList },
            otherColumn = { StudentListsStudents.studentList }
        ).select(Polls.columns)
            .where { StudentListsStudents.studentId eq studentId and (Polls.id eq id) }
            .toList()
            .map {
                PollEntity.wrapRow(it).toDomain()
            }
            .firstOrNull()
    }

    override suspend fun findById(id: Int): Poll? = dbQuery {
        PollEntity.findById(id)?.toDomain()
    }

    override suspend fun findByIdOfPollCreator(id: Int, pollCreatorId: Int): Poll? = dbQuery {
        PollEntity.find { (Polls.id eq id and filterByPollCreator(pollCreatorId)) }
            .firstOrNull()?.toDomain()
    }

    override suspend fun findAllOfPollCreator(
        ended: Boolean?,
        from: LocalDate?,
        to: LocalDate?,
        pollCreatorId: Int
    ): Array<Poll> = dbQuery {
        with(Clock.System.todayIn(TimeZone.currentSystemDefault())) {
            val endedFilter: Op<Boolean> = ended?.let {
                if (ended) Polls.endDate less this
                else Polls.endDate greaterEq this
            } ?: Op.TRUE
            val fromFilter: Op<Boolean> = from?.let { Polls.startDate greaterEq from } ?: Op.TRUE
            val toFilter: Op<Boolean> = to?.let { Polls.endDate lessEq to } ?: Op.TRUE

            PollEntity.find { (endedFilter and fromFilter and toFilter and filterByPollCreator(pollCreatorId)) }
                .map { it.toDomain() }
                .toTypedArray()
        }

    }

    override suspend fun create(
        name: String,
        from: LocalDate,
        to: LocalDate,
        studentListId: Int,
        pollCreatorId: Int
    ): Poll = dbQuery {
        val entity = PollEntity.new {
            this.name = name
            startDate = from
            endDate = to
            pollCreator = PollCreatorEntity[pollCreatorId]
            studentList = StudentListEntity[studentListId]
        }

        entity.toDomain()
    }

    override suspend fun deleteOfPollCreator(id: Int, pollCreatorId: Int): Boolean = dbQuery {
        PollEntity.find { (Polls.id eq id and filterByPollCreator(pollCreatorId)) }
            .firstOrNull()?.also { it.delete() } != null
    }

    override suspend fun patchOfPollCreator(
        id: Int,
        name: String?,
        to: LocalDate?,
        studentListId: Int?,
        pollCreatorId: Int
    ): Boolean = dbQuery {
        PollEntity.find { (Polls.id eq id and filterByPollCreator(pollCreatorId)) }
            .firstOrNull()?.apply {
                name?.let { this.name = it }
                to?.let { endDate = it }
                studentListId?.let { studentList = StudentListEntity[it] }
            } ?: return@dbQuery false

        true
    }

    override suspend fun findByQuestionId(questionId: Int): Poll? = dbQuery {
        Questions.innerJoin(
            otherTable = Polls,
            onColumn = { Questions.poll },
            otherColumn = { Polls.id }
        ).select(Polls.columns)
            .where { Questions.id eq questionId }
            .toList()
            .map {
                PollEntity.wrapRow(it).toDomain()
            }
            .firstOrNull()
    }
}