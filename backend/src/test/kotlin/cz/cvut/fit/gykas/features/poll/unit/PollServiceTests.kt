package cz.cvut.fit.gykas.features.poll.unit

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.application.PollService
import cz.cvut.fit.gykas.features.poll.application.PollWriteResult
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents
import cz.cvut.fit.gykas.features.teacher.domain.Teacher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PollServiceTests {
    private val from = LocalDate(2099, 1, 10)
    private val to = LocalDate(2099, 1, 20)
    private val dayBefore = LocalDate(2099, 1, 9)
    private val teacher = Teacher(3, "Petr", "Svetr", "petr.svetr", true)
    private val open = Question.Open(id = 100, name = "Co se ti líbilo?")
    private val close = Question.Close(
        id = 101, name = "Tempo", choices = listOf(Choice("pomalé"), Choice("rychlé")), mandatory = true
    )
    private val poll = Poll(10, "Hodnocení výuky", from, to, listOf(open, close), teacher)
    private val otherPoll = poll.copy(id = 11, name = "Hodnocení akce")

    private val untrimmedQuestions = listOf(
        Question.Open(name = " Co se ti líbilo? "),
        Question.Close(name = " Tempo  ", choices = listOf(Choice("pomalé "), Choice(" rychlé")), mandatory = true),
    )

    // Strict mocks: a call with any other arguments than the stubbed ones fails the test.
    private val pollRepository = mockk<PollRepository>()
    private val questionRepository = mockk<QuestionRepository>()
    private val studentListRepository = mockk<StudentListRepository>()
    private val service = PollService(pollRepository, questionRepository, studentListRepository)

    @Test
    fun findsById() = runBlocking {
        coEvery { pollRepository.findById(10) } returns poll
        coEvery { pollRepository.findById(99) } returns null

        assertEquals(poll, service.findById(10))
        assertEquals(null, service.findById(99))
    }

    @Test
    fun findsAllPaginatedOfStudent() = runBlocking {
        val first = Page(1L, 2, 1, listOf(poll))
        val second = Page(2L, 2, 1, listOf(otherPoll))
        val empty = Page<Poll>(1L, 0, 1, listOf())
        coEvery { pollRepository.findPaginatedOfStudent(PageRequest(1L, 1), 5) } returns first
        coEvery { pollRepository.findPaginatedOfStudent(PageRequest(2L, 1), 5) } returns second
        coEvery { pollRepository.findPaginatedOfStudent(PageRequest(1L, 1), 6) } returns empty

        assertEquals(first, service.findAllPaginatedOfStudent(PageRequest(1L, 1), 5))
        assertEquals(second, service.findAllPaginatedOfStudent(PageRequest(2L, 1), 5))
        assertEquals(empty, service.findAllPaginatedOfStudent(PageRequest(1L, 1), 6))
    }

    @Test
    fun findsByIdOfStudent() = runBlocking {
        coEvery { pollRepository.findByIdOfStudent(10, 5) } returns poll
        coEvery { pollRepository.findByIdOfStudent(10, 6) } returns null

        assertEquals(poll, service.findByIdOfStudent(10, 5))
        assertEquals(null, service.findByIdOfStudent(10, 6))
    }

    @Test
    fun findsAllOfPollCreatorWithFilters() = runBlocking {
        coEvery {
            pollRepository.findAllOfPollCreator(null, null, null, 3)
        } returns arrayOf(poll, otherPoll)
        coEvery {
            pollRepository.findAllOfPollCreator(true, null, null, 3)
        } returns arrayOf(poll)
        coEvery {
            pollRepository.findAllOfPollCreator(false, from, to, 3)
        } returns arrayOf(otherPoll)
        coEvery {
            pollRepository.findAllOfPollCreator(null, null, null, 4)
        } returns arrayOf()

        assertContentEquals(
            arrayOf(poll, otherPoll),
            service.findAllOfPollCreator(null, null, null, 3)
        )
        assertContentEquals(
            arrayOf(poll),
            service.findAllOfPollCreator(true, null, null, 3)
        )
        assertContentEquals(
            arrayOf(otherPoll),
            service.findAllOfPollCreator(false, from, to, 3)
        )
        assertContentEquals(
            arrayOf(),
            service.findAllOfPollCreator(null, null, null, 4)
        )
    }

    @Test
    fun findsByIdOfPollCreator() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery { pollRepository.findByIdOfPollCreator(10, 4) } returns null

        assertEquals(poll, service.findByIdOfPollCreator(10, 3))
        assertEquals(null, service.findByIdOfPollCreator(10, 4))
    }

    @Test
    fun createTrimsNameAndQuestions() = runBlocking {
        stubStudentListDeepCopy(pollCreatorId = 3, sourceId = 7, copyId = 70)
        coEvery {
            pollRepository.create("Hodnocení výuky", from, to, 70, 3)
        } returns poll.copy(questions = listOf())
        coEvery { pollRepository.findById(10) } returns poll
        stubQuestionCreation()

        assertEquals(
            PollWriteResult.Created(poll),
            service.create("  Hodnocení výuky ", from, to, 7, 3, untrimmedQuestions)
        )
        coVerify(exactly = 1) {
            studentListRepository.createOfPollCreator(3, null, listOf(101, 102))
        }
        verifyQuestionsCreated()
    }

    @Test
    fun createRejectsEndBeforeStart() = runBlocking {
        assertEquals(
            PollWriteResult.Invalid,
            service.create(
                "Hodnocení výuky",
                from,
                dayBefore,
                7,
                3,
                untrimmedQuestions
            )
        )
        coVerify(exactly = 0) {
            studentListRepository.createOfPollCreator(any(), any(), any())
        }
        coVerify(exactly = 0) {
            pollRepository.create(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun createAcceptsSingleDayPoll() = runBlocking {
        val singleDay = poll.copy(to = from, questions = listOf())
        stubStudentListDeepCopy(pollCreatorId = 3, sourceId = 7, copyId = 70)
        coEvery {
            pollRepository.create("Hodnocení výuky", from, from, 70, 3)
        } returns singleDay
        coEvery { pollRepository.findById(10) } returns singleDay

        assertEquals(
            PollWriteResult.Created(singleDay),
            service.create("Hodnocení výuky", from, from, 7, 3, listOf())
        )
        coVerify(exactly = 1) {
            studentListRepository.createOfPollCreator(3, null, listOf(101, 102))
        }
    }

    @Test
    fun createRejectsBlankName() = runBlocking {
        for (name in listOf("", "   ")) {
            assertEquals(
                PollWriteResult.Invalid,
                service.create(name, from, to, 7, 3, untrimmedQuestions)
            )
        }
        coVerify(exactly = 0) {
            studentListRepository.createOfPollCreator(any(), any(), any())
        }
        coVerify(exactly = 0) {
            pollRepository.create(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun createRejectsCloseQuestionWithoutChoices() = runBlocking {
        val invalidQuestions = listOf(Question.Close(name = "Tempo", choices = listOf()))

        assertEquals(
            PollWriteResult.Invalid,
            service.create(
                "Hodnocení výuky",
                from,
                to,
                7,
                3,
                invalidQuestions
            )
        )
        coVerify(exactly = 0) {
            studentListRepository.createOfPollCreator(any(), any(), any())
        }
        coVerify(exactly = 0) {
            pollRepository.create(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun createRejectsMissingOrForeignStudentList() = runBlocking {
        coEvery { studentListRepository.findByIdOfPollCreator(3, 7) } returns null

        assertEquals(
            PollWriteResult.Invalid,
            service.create(
                "Hodnocení výuky",
                from,
                to,
                7,
                3,
                untrimmedQuestions
            )
        )
        coVerify(exactly = 0) {
            studentListRepository.createOfPollCreator(any(), any(), any())
        }
        coVerify(exactly = 0) {
            pollRepository.create(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun deletesOfPollCreator() = runBlocking {
        coEvery { pollRepository.deleteOfPollCreator(10, 3) } returns true
        coEvery { pollRepository.deleteOfPollCreator(10, 4) } returns false

        assertEquals(true, service.deleteOfPollCreator(10, 3))
        assertEquals(false, service.deleteOfPollCreator(10, 4))
    }

    @Test
    fun patchTrimsNameAndReplacesQuestions() = runBlocking {
        val newTo = LocalDate(2099, 1, 30)
        stubStudentListDeepCopy(pollCreatorId = 3, sourceId = 8, copyId = 80)
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery {
            pollRepository.patchOfPollCreator(10, "Nový název", newTo, 80, 3)
        } returns true
        coEvery { questionRepository.delete(open.id) } returns true
        coEvery { questionRepository.delete(close.id) } returns true
        stubQuestionCreation()

        assertEquals(
            PollWriteResult.Patched,
            service.patchOfPollCreator(
                10,
                "  Nový název ",
                newTo,
                8,
                untrimmedQuestions,
                3
            )
        )
        coVerify(exactly = 1) {
            studentListRepository.createOfPollCreator(3, null, listOf(101, 102))
        }
        coVerify(exactly = 1) {
            pollRepository.patchOfPollCreator(10, "Nový název", newTo, 80, 3)
        }
        coVerify(exactly = 1) { questionRepository.delete(open.id) }
        coVerify(exactly = 1) { questionRepository.delete(close.id) }
        verifyQuestionsCreated()
    }

    @Test
    fun patchWithoutQuestionsKeepsThem() = runBlocking {
        stubStudentListDeepCopy(pollCreatorId = 3, sourceId = 8, copyId = 80)
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery {
            pollRepository.patchOfPollCreator(10, null, null, 80, 3)
        } returns true

        assertEquals(
            PollWriteResult.Patched,
            service.patchOfPollCreator(
                10,
                null,
                null,
                8,
                null,
                3
            )
        )
        coVerify(exactly = 1) {
            studentListRepository.createOfPollCreator(3, null, listOf(101, 102))
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchRejectsMissingOrForeignStudentList() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery { studentListRepository.findByIdOfPollCreator(3, 8) } returns null

        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(
                10,
                null,
                null,
                8,
                untrimmedQuestions,
                3
            )
        )
        coVerify(exactly = 0) {
            studentListRepository.createOfPollCreator(any(), any(), any())
        }
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchRejectsAlreadyStartedPoll() = runBlocking {
        val startedPoll = poll.copy(
            from = LocalDate(2020, 1, 10),
            to = LocalDate(2099, 1, 20)
        )
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns startedPoll

        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(
                10,
                "Nový název",
                null,
                null,
                null,
                3
            )
        )
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchRejectsEndBeforeStart() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll

        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(
                10,
                "Nový název",
                dayBefore,
                null,
                untrimmedQuestions,
                3
            )
        )
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchOfMissingPollIsNotFound() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(99, 3) } returns null

        assertEquals(
            PollWriteResult.NotFound,
            service.patchOfPollCreator(
                99,
                "Nový název",
                null,
                null,
                untrimmedQuestions,
                3
            )
        )
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchByAnotherPollCreatorIsNotFound() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 4) } returns null

        // Invalid input must not reveal that the poll exists either.
        for (end in listOf(to, dayBefore)) {
            assertEquals(
                PollWriteResult.NotFound,
                service.patchOfPollCreator(
                    10,
                    "Nový název",
                    end,
                    null,
                    untrimmedQuestions,
                    4
                )
            )
        }
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    @Test
    fun patchOfPollDeletedMeanwhileIsNotFound() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery {
            pollRepository.patchOfPollCreator(10, "Nový název", null, null, 3)
        } returns false

        assertEquals(
            PollWriteResult.NotFound,
            service.patchOfPollCreator(
                10,
                "Nový název",
                null,
                null,
                untrimmedQuestions,
                3
            )
        )
        verifyQuestionsUntouched()
    }

    @Test
    fun patchAcceptsSingleDayPoll() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll
        coEvery {
            pollRepository.patchOfPollCreator(10, null, from, null, 3)
        } returns true

        assertEquals(
            PollWriteResult.Patched,
            service.patchOfPollCreator(
                10,
                null,
                from,
                null,
                null,
                3
            )
        )
    }

    @Test
    fun patchRejectsBlankName() = runBlocking {
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns poll

        for (name in listOf("", "   ")) {
            assertEquals(
                PollWriteResult.Invalid,
                service.patchOfPollCreator(
                    10,
                    name,
                    null,
                    null,
                    untrimmedQuestions,
                    3
                )
            )
        }
        coVerify(exactly = 0) {
            pollRepository.patchOfPollCreator(any(), any(), any(), any(), any())
        }
        verifyQuestionsUntouched()
    }

    private fun stubStudentListDeepCopy(
        pollCreatorId: Int,
        sourceId: Int,
        copyId: Int,
        studentIds: List<Int> = listOf(101, 102)
    ) {
        val sourceList = mockk<StudentListWithStudents> {
            every { students } returns studentIds.map { studentId ->
                mockk { every { id } returns studentId }
            }
        }
        val copiedList = mockk<StudentList> {
            every { id } returns copyId
        }
        coEvery {
            studentListRepository.findByIdOfPollCreator(pollCreatorId, sourceId)
        } returns sourceList
        coEvery {
            studentListRepository.createOfPollCreator(pollCreatorId, null, studentIds)
        } returns copiedList
    }

    private fun stubQuestionCreation() {
        coEvery {
            questionRepository.create(
                10,
                "Co se ti líbilo?",
                false,
                Question.Open::class,
                listOf()
            )
        } returns open
        coEvery {
            questionRepository.create(
                10,
                "Tempo",
                true,
                Question.Close::class,
                listOf("pomalé", "rychlé")
            )
        } returns close
    }

    private fun verifyQuestionsCreated() {
        coVerify(exactly = 1) {
            questionRepository.create(
                10,
                "Co se ti líbilo?",
                false,
                Question.Open::class,
                listOf()
            )
        }
        coVerify(exactly = 1) {
            questionRepository.create(
                10,
                "Tempo",
                true,
                Question.Close::class,
                listOf("pomalé", "rychlé")
            )
        }
    }

    private fun verifyQuestionsUntouched() {
        coVerify(exactly = 0) { questionRepository.delete(any()) }
        coVerify(exactly = 0) {
            questionRepository.create(any(), any(), any(), any(), any())
        }
    }

    @Test
    fun patchAllowsChangingOnlyEndDateOnActivePoll() = runBlocking {
        val activePoll = poll.copy(from = LocalDate(2020, 1, 10), to = LocalDate(2099, 1, 20))
        val extendedTo = LocalDate(2099, 6, 30)
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns activePoll
        coEvery { pollRepository.patchOfPollCreator(10, null, extendedTo, null, 3) } returns true

        assertEquals(
            PollWriteResult.Patched,
            service.patchOfPollCreator(10, null, extendedTo, null, null, 3)
        )
        verifyQuestionsUntouched()
    }

    @Test
    fun patchRejectsOtherFieldsOrPastEndDateOnActivePoll() = runBlocking {
        val activePoll = poll.copy(from = LocalDate(2020, 1, 10), to = LocalDate(2099, 1, 20))
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns activePoll

        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(10, "Nový název", LocalDate(2099, 6, 30), null, null, 3)
        )
        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(10, null, LocalDate(2020, 1, 15), null, null, 3)
        )
        coVerify(exactly = 0) { pollRepository.patchOfPollCreator(any(), any(), any(), any(), any()) }
    }

    @Test
    fun patchRejectsReopeningEndedPoll() = runBlocking {
        val endedPoll = poll.copy(from = LocalDate(2020, 1, 10), to = LocalDate(2020, 1, 20))
        coEvery { pollRepository.findByIdOfPollCreator(10, 3) } returns endedPoll

        assertEquals(
            PollWriteResult.Invalid,
            service.patchOfPollCreator(10, null, LocalDate(2099, 6, 30), null, null, 3)
        )
        coVerify(exactly = 0) { pollRepository.patchOfPollCreator(any(), any(), any(), any(), any()) }
    }
}