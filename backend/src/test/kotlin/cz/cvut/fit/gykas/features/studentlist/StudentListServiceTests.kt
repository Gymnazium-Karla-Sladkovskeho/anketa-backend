package cz.cvut.fit.gykas.features.studentlist

import cz.cvut.fit.gykas.features.pollcreator.domain.PollCreator
import cz.cvut.fit.gykas.features.student.domain.Student
import cz.cvut.fit.gykas.features.studentlist.application.StudentListService
import cz.cvut.fit.gykas.features.studentlist.domain.ExplicitStudentList
import cz.cvut.fit.gykas.features.studentlist.domain.DeleteStudentListResult
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlin.collections.toTypedArray
import kotlin.test.Test
import kotlin.test.assertEquals


class StudentListServiceTests {
    private val pollCreatorToStudentLists = mapOf(
        PollCreator(1) to listOf(
            StudentList(1, "myList"),
            StudentList(2, "myList2"),
            StudentList(3, ""),
        ),
        PollCreator(2) to listOf(
            StudentList(4, "myList"),
            StudentList(5, "myList2"),
            StudentList(6, ""),
        )
    )

    val stud = Student(1, "name", "lastname", "className", "username")

    private val studentListService: StudentListService

    init {
        val slr = mockk<StudentListRepository>()

        for ((creator, listOfStudLists) in pollCreatorToStudentLists) {
            val exp = listOfStudLists
                .toTypedArray()
                .take(2)
                .map { ExplicitStudentList(it.id, it.name!!) }
                .toTypedArray()

            coEvery { slr.findAllOfPollCreator(creator.id) } returns exp

            coEvery { slr.deleteOfPollCreator(creator.id, any()) } returns DeleteStudentListResult.NOT_FOUND
            coEvery { slr.createOfPollCreator(creator.id,
                "new",
                listOf(1)) } returns StudentList(7, "new")
            coEvery { slr.findByIdOfPollCreator(creator.id, any()) } returns null
            coEvery { slr.findByNameOfPollCreator(creator.id, any()) } returns null

            for ((id, name) in listOfStudLists) {
                val slws = StudentListWithStudents(id, name, listOf(stud))
                coEvery { slr.findByIdOfPollCreator(creator.id, id) } returns slws
                coEvery { slr.deleteOfPollCreator(creator.id, id) } returns DeleteStudentListResult.DELETED
                coEvery { slr.updateOfPollCreator(creator.id,
                    id,
                    "edit",
                    any()) } returns StudentList(id, "edit")

                if (name != null)
                    coEvery { slr.findByNameOfPollCreator(creator.id, name) } returns
                            StudentList(id, name)
            }
        }

        studentListService = StudentListService(slr)
    }

    @Test
    fun getsListsById() = runBlocking {
        for ((pollCreator, lists) in pollCreatorToStudentLists) {
            for ((id, name) in lists) {
                assertEquals(
                    StudentListWithStudents(id, name, listOf(stud)),
                    studentListService.findByIdOfPollCreator(pollCreator.id, id)
                )
            }
        }
    }

    @Test
    fun getListsByIdFails() = runBlocking {
        for (i in 1..3) {
            assertEquals(null,studentListService.findByIdOfPollCreator(2, i))
        }

        for (i in 4..6) {
            assertEquals(null,studentListService.findByIdOfPollCreator(1, i))
        }
    }

    @Test
    fun getsAllExplicit() = runBlocking {
        for (i in listOf(PollCreator(1), PollCreator(2))) {
            val exp = pollCreatorToStudentLists[i]!!.toTypedArray()
                .take(2)
                .map { ExplicitStudentList(it.id, it.name!!) }
                .toTypedArray()

            assertEquals(
                exp.toList(),
                studentListService.findAllOfPollCreator(i.id).toList())
        }
    }

    @Test
    fun deletesListById() = runBlocking {
        for (i in 1..3) {
            assertEquals(DeleteStudentListResult.DELETED,studentListService.deleteOfPollCreator(1, i))
        }

        for (i in 4..6) {
            assertEquals(DeleteStudentListResult.DELETED,studentListService.deleteOfPollCreator(2, i))
        }
    }

    @Test
    fun deleteListByIdFails() = runBlocking {
        for (i in 1..3) {
            assertEquals(DeleteStudentListResult.NOT_FOUND,studentListService.deleteOfPollCreator(2, i))
        }

        for (i in 4..6) {
            assertEquals(DeleteStudentListResult.NOT_FOUND,studentListService.deleteOfPollCreator(1, i))
        }
    }

    @Test
    fun updatesListById() = runBlocking {
        for (i in 1..3) {
            val upd = studentListService.updateOfPollCreator(
                1,
                i,
                "edit",
                listOf(stud.id)
            )
            assertEquals(true,upd)
        }

        for (i in 4..6) {
            val upd = studentListService.updateOfPollCreator(
                2,
                i,
                "edit",
                listOf(stud.id)
            )

            assertEquals(true, upd)
        }
    }

    @Test
    fun updateListByIdFails() = runBlocking {
        for (i in 1..3) {
            val upd = studentListService.updateOfPollCreator(
                1,
                i,
                "",
                listOf(stud.id)
            )

            assertEquals(false,upd)
        }

        for (i in 4..6) {
            val upd = studentListService.updateOfPollCreator(
                2,
                i,
                "",
                listOf(stud.id)
            )

            assertEquals(false, upd)
        }

        for (i in 1..3) {
            val upd = studentListService.updateOfPollCreator(
                2,
                i,
                "edit",
                listOf(stud.id)
            )
            assertEquals(false,upd)
        }

        for (i in 4..6) {
            val upd = studentListService.updateOfPollCreator(
                1,
                i,
                "edit",
                listOf(stud.id)
            )

            assertEquals(false, upd)
        }

        val upd = studentListService.updateOfPollCreator(
            1,
            1,
            "myList2",
            listOf(stud.id)
        )
        val upd2 = studentListService.updateOfPollCreator(
            1,
            1,
            null,
            listOf(stud.id)
        )
        assertEquals(false,upd)
        assertEquals(false,upd2)
    }
}