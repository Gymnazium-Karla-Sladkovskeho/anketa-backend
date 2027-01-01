package cz.cvut.fit.gykas.features.poll.unit

import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.poll.application.AnswerService
import cz.cvut.fit.gykas.features.poll.application.AnswerWriteResult
import cz.cvut.fit.gykas.features.poll.domain.Answer
import cz.cvut.fit.gykas.features.poll.domain.AnswerRepository
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue.IntVal
import cz.cvut.fit.gykas.features.poll.domain.AnswerValue.StringVal
import cz.cvut.fit.gykas.features.poll.domain.Poll
import cz.cvut.fit.gykas.features.poll.domain.PollRepository
import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.QuestionRepository
import cz.cvut.fit.gykas.features.teacher.domain.Teacher
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock

class AnswerServiceTests {
    private data class SavedAnswer(val questionId: Int, val studentId: Int, val text: String)

    private val studentId = 5
    private val teacher = Teacher(3, "Petr", "Svetr", "petr.svetr", true)
    private val open = Question.Open(id = 100, name = "Co se ti líbilo?")

    // "3" is a choice on purpose: a numeric text must stay a text.
    private val close = Question.Close(
        id = 101, name = "Tempo", choices = listOf(Choice("pomalé"), Choice("rychlé"), Choice("3"))
    )
    private val numeric = Question.Numeric(id = 102, name = "Známka")

    private val activePoll = Poll(
        id = 10,
        name = "Hodnocení výuky",
        from = LocalDate(2020, 1, 1),
        to = LocalDate(2099, 12, 31),
        questions = listOf(open, close, numeric),
        teacher = teacher
    )

    private val validOpen = listOf(StringVal("Všechno"), StringVal("42"))
    private val invalidOpen = listOf(StringVal(""), StringVal("  \t\n"), IntVal(42))
    private val validClose = listOf(StringVal("pomalé"), StringVal("rychlé"), StringVal("3"))
    private val invalidClose = listOf(StringVal("střední"), StringVal(""), IntVal(3))
    private val validNumeric = (1..4).map { IntVal(it) }
    private val invalidNumeric = listOf(IntVal(0), IntVal(5), IntVal(-1), StringVal("2"), StringVal("dobré"))

    /** Everything written through [answerRepository], in the order of writing. */
    private val saved = mutableListOf<SavedAnswer>()
    private val numericIds = mutableSetOf(numeric.id)
    private val answerRepository = mockk<AnswerRepository>()
    private val questionRepository = mockk<QuestionRepository>()
    private val pollRepository = mockk<PollRepository>()
    private val service = AnswerService(answerRepository, questionRepository, pollRepository)

    init {
        // Same as the real repository: only text is stored, its type is given by the question.
        coEvery { answerRepository.create(any(), any(), any()) } answers {
            val text = thirdArg<String>()
            saved += SavedAnswer(firstArg(), secondArg(), text)
            if (firstArg<Int>() in numericIds) IntVal(text.toInt()) else StringVal(text)
        }
        coEvery { answerRepository.findById(any(), any()) } returns null
        coEvery { questionRepository.findById(any()) } returns null
        coEvery { pollRepository.findByQuestionId(any()) } returns activePoll
    }

    @Test
    fun findsAllPaginatedOfPoll() = runBlocking {
        val first = Page(1L, 2, 1, listOf(Answer(listOf(StringVal("Všechno"), null, IntVal(1)))))
        val second = Page(2L, 2, 1, listOf(Answer(listOf(StringVal("Nic"), IntVal(4)))))
        val empty = Page<Answer>(1L, 0, 1, listOf())
        coEvery { answerRepository.findAllPaginatedOfPoll(10, PageRequest(1L, 1)) } returns first
        coEvery { answerRepository.findAllPaginatedOfPoll(10, PageRequest(2L, 1)) } returns second
        coEvery { answerRepository.findAllPaginatedOfPoll(99, PageRequest(1L, 1)) } returns empty

        assertEquals(first, service.findAllPaginatedOfPoll(10, PageRequest(1L, 1)))
        assertEquals(second, service.findAllPaginatedOfPoll(10, PageRequest(2L, 1)))
        assertEquals(empty, service.findAllPaginatedOfPoll(99, PageRequest(1L, 1)))
    }

    @Test
    fun createValidatesEveryCombinationOfQuestionsAndAnswers() = runBlocking {
        for (openMandatory in listOf(true, false))
            for (closeMandatory in listOf(true, false))
                for (numericMandatory in listOf(true, false)) {
                    val questions = listOf(
                        open.copy(mandatory = openMandatory),
                        close.copy(mandatory = closeMandatory),
                        numeric.copy(mandatory = numericMandatory),
                    )

                    for (openAnswer in validOpen + invalidOpen + null)
                        for (closeAnswer in validClose + invalidClose + null)
                            for (numericAnswer in validNumeric + invalidNumeric + null) {
                                val valid = (openAnswer in validOpen || openAnswer == null && !openMandatory) &&
                                        (closeAnswer in validClose || closeAnswer == null && !closeMandatory) &&
                                        (numericAnswer in validNumeric || numericAnswer == null && !numericMandatory)

                                assertCreate(questions, listOf(openAnswer, closeAnswer, numericAnswer), valid)
                            }
                }
    }

    @Test
    fun createKeepsAnswersPairedWithQuestionsInAnyOrder() = runBlocking {
        val pairs = listOf(open to StringVal("Všechno"), close to StringVal("rychlé"), numeric to IntVal(2))

        for (a in pairs) for (b in pairs - a) for (c in pairs - a - b) {
            val ordered = listOf(a, b, c)
            assertCreate(ordered.map { it.first }, ordered.map { it.second }, valid = true)

            // Skipping one answer must not shift the others to a different question.
            for (skipped in ordered.indices) {
                assertCreate(
                    ordered.map { it.first },
                    ordered.mapIndexed { i, pair -> pair.second.takeIf { i != skipped } },
                    valid = true
                )
            }
        }
    }

    @Test
    fun createKeepsOrderOfQuestionsOfTheSameType() = runBlocking {
        assertCreate(
            listOf(numeric.copy(id = 7), numeric.copy(id = 3), numeric.copy(id = 5)),
            listOf(IntVal(4), IntVal(1), IntVal(3)),
            valid = true
        )
    }

    @Test
    fun createAcceptsChoiceWithSurroundingSpaces() = runBlocking {
        coEvery { questionRepository.findById(close.id) } returns close

        assertIs<AnswerWriteResult.Created>(service.create(listOf(close.id), listOf(StringVal(" pomalé ")), studentId))
        assertEquals(close.id, saved.single().questionId)
    }

    @Test
    fun createRejectsEmptyQuestions() = runBlocking {
        assertEquals(AnswerWriteResult.Invalid, service.create(listOf(), listOf(), studentId))
        assertEquals(listOf(), saved)
    }

    @Test
    fun createRejectsDifferentNumberOfAnswersThanQuestions() = runBlocking {
        for (mandatory in listOf(true, false)) {
            val questions = listOf(open.copy(mandatory = mandatory), numeric.copy(mandatory = mandatory))

            for (answers in listOf(
                listOf(),
                listOf(StringVal("Všechno")),
                listOf(StringVal("Všechno"), IntVal(1), IntVal(2)),
                listOf(StringVal("Všechno"), IntVal(1), null),
            )) {
                assertCreate(questions, answers, valid = false)
            }
        }
    }

    @Test
    fun createRejectsUnknownQuestion() = runBlocking {
        coEvery { questionRepository.findById(open.id) } returns open

        for (answer in listOf(StringVal("Všechno"), null)) {
            assertEquals(
                AnswerWriteResult.Invalid,
                service.create(listOf(open.id, 999), listOf(StringVal("Všechno"), answer), studentId)
            )
        }
        assertEquals(listOf(), saved)
    }

    @Test
    fun createRejectsWhenPollNotFoundForQuestion() = runBlocking {
        coEvery { pollRepository.findByQuestionId(open.id) } returns null
        coEvery { questionRepository.findById(open.id) } returns open

        assertEquals(
            AnswerWriteResult.Invalid,
            service.create(listOf(open.id), listOf(StringVal("Všechno")), studentId)
        )
        assertEquals(listOf(), saved)
    }

    @Test
    fun createRejectsFuturePoll() = runBlocking {
        val futurePoll = activePoll.copy(from = LocalDate(2099, 1, 1), to = LocalDate(2099, 12, 31))
        coEvery { pollRepository.findByQuestionId(open.id) } returns futurePoll
        coEvery { questionRepository.findById(open.id) } returns open

        assertEquals(
            AnswerWriteResult.Invalid,
            service.create(listOf(open.id), listOf(StringVal("Všechno")), studentId)
        )
        assertEquals(listOf(), saved)
    }

    @Test
    fun createRejectsEndedPoll() = runBlocking {
        val endedPoll = activePoll.copy(from = LocalDate(2020, 1, 1), to = LocalDate(2020, 12, 31))
        coEvery { pollRepository.findByQuestionId(open.id) } returns endedPoll
        coEvery { questionRepository.findById(open.id) } returns open

        assertEquals(
            AnswerWriteResult.Invalid,
            service.create(listOf(open.id), listOf(StringVal("Všechno")), studentId)
        )
        assertEquals(listOf(), saved)
    }

    @Test
    fun createAcceptsPollActiveToday() = runBlocking {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val singleDayPoll = activePoll.copy(from = today, to = today)
        coEvery { pollRepository.findByQuestionId(open.id) } returns singleDayPoll
        coEvery { questionRepository.findById(open.id) } returns open

        assertIs<AnswerWriteResult.Created>(
            service.create(listOf(open.id), listOf(StringVal("Všechno")), studentId)
        )
        assertEquals(listOf(SavedAnswer(open.id, studentId, "Všechno")), saved)
    }

    @Test
    fun createReturnsConflictWhenStudentAlreadyAnswered() = runBlocking {
        coEvery { questionRepository.findById(open.id) } returns open
        coEvery { questionRepository.findById(numeric.id) } returns numeric
        // Even if only one question already has an answer, the whole submission must fail with Conflict.
        coEvery { answerRepository.findById(numeric.id, studentId) } returns mockk()

        assertEquals(
            AnswerWriteResult.Conflict,
            service.create(listOf(open.id, numeric.id), listOf(StringVal("Všechno"), IntVal(2)), studentId)
        )
        assertEquals(listOf(), saved)
    }

    /** Checks both the result and what was stored; an invalid input must not store even its valid part. */
    private suspend fun assertCreate(questions: List<Question>, answers: List<AnswerValue?>, valid: Boolean) {
        saved.clear()
        for (question in questions) {
            coEvery { questionRepository.findById(question.id) } returns question
            if (question is Question.Numeric) numericIds += question.id
        }

        val result = service.create(questions.map { it.id }, answers, studentId)

        val message = "questions: $questions, answers: $answers"
        if (!valid) {
            assertEquals(AnswerWriteResult.Invalid, result, message)
            assertEquals(listOf(), saved, message)
            return
        }

        assertEquals(AnswerWriteResult.Created(Answer(answers)), result, message)
        assertEquals(
            questions.zip(answers).mapNotNull { (question, answer) ->
                when (answer) {
                    null -> null
                    is IntVal -> SavedAnswer(question.id, studentId, answer.value.toString())
                    is StringVal -> SavedAnswer(question.id, studentId, answer.value)
                }
            },
            saved,
            message
        )
    }
}