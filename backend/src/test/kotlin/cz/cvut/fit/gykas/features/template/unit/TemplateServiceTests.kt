package cz.cvut.fit.gykas.features.template.unit

import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.template.application.TemplateService
import cz.cvut.fit.gykas.features.template.application.TemplateWriteResult
import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.TemplateRepository
import cz.cvut.fit.gykas.features.template.domain.TemplateScope
import cz.cvut.fit.gykas.features.template.domain.TemplateSummary
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateServiceTests {
    private val teacher = TemplateScope.Personal(3)
    private val questions = listOf(
        Question.Open("Co se ti líbilo?"),
        Question.Close("Tempo", listOf(Choice("pomalé"), Choice("rychlé")), mandatory = true),
    )
    private val template = Template(10, 3, "Hodnocení výuky", false, questions)

    private val repository = mockk<TemplateRepository>()
    private val service = TemplateService(repository)

    @Test
    fun createTrimsNameAndQuestions() = runBlocking {
        coEvery { repository.existsByName(teacher, "Hodnocení výuky", null) } returns false
        coEvery { repository.create(teacher, 3, "Hodnocení výuky", questions) } returns template

        val result = service.create(
            teacher, 3, "  Hodnocení výuky ",
            listOf(
                Question.Open(" Co se ti líbilo? "),
                Question.Close("Tempo", listOf(Choice("pomalé "), Choice(" rychlé")), mandatory = true),
            )
        )

        assertEquals(TemplateWriteResult.Created(template), result)
    }

    @Test
    fun createRejectsDuplicateNameInSameScope() = runBlocking {
        coEvery { repository.existsByName(teacher, "Hodnocení výuky", null) } returns true

        assertEquals(TemplateWriteResult.DuplicateName, service.create(teacher, 3, "Hodnocení výuky", questions))
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any()) }
    }

    @Test
    fun createChecksNameOnlyInItsOwnScope() = runBlocking {
        // Personal and global names are independent (ADR-0004): only the target scope is asked.
        val global = template.copy(creatorId = 2, isGlobal = true)
        coEvery { repository.existsByName(TemplateScope.Global, "Hodnocení výuky", null) } returns false
        coEvery { repository.create(TemplateScope.Global, 2, "Hodnocení výuky", questions) } returns global

        assertEquals(
            TemplateWriteResult.Created(global),
            service.create(TemplateScope.Global, 2, "Hodnocení výuky", questions)
        )
        coVerify(exactly = 0) { repository.existsByName(teacher, any(), any()) }
    }

    @Test
    fun createRejectsInvalidInput() = runBlocking {
        val tooManyQuestions = List(Template.MAX_QUESTIONS + 1) { Question.Open("Otázka $it") }

        for ((name, qs) in listOf(
            "   " to questions,
            "a".repeat(Template.MAX_NAME_LENGTH + 1) to questions,
            "Název\u0000" to questions,
            "Název" to listOf(Question.Close("Tempo", emptyList())),
            "Název" to tooManyQuestions,
        )) {
            assertEquals(TemplateWriteResult.Invalid, service.create(teacher, 3, name, qs), name.take(20))
        }
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any()) }
    }

    @Test
    fun createAcceptsLimitsExactly() = runBlocking {
        val name = "a".repeat(Template.MAX_NAME_LENGTH)
        val qs = List(Template.MAX_QUESTIONS) { Question.Open("Otázka $it") }
        coEvery { repository.existsByName(teacher, name, null) } returns false
        coEvery { repository.create(teacher, 3, name, qs) } returns template

        assertEquals(TemplateWriteResult.Created(template), service.create(teacher, 3, name, qs))
    }

    @Test
    fun updateOfTemplateOutsideScopeIsNotFound() = runBlocking {
        coEvery { repository.existsByName(teacher, "Název", 99) } returns false
        coEvery { repository.update(teacher, 99, "Název", questions) } returns false

        assertEquals(TemplateWriteResult.NotFound, service.update(teacher, 99, "Název", questions))
    }

    @Test
    fun updateMayKeepItsOwnNameAndNeverReadsOldQuestions() = runBlocking {
        coEvery { repository.existsByName(teacher, "Hodnocení výuky", 10) } returns false
        coEvery { repository.update(teacher, 10, "Hodnocení výuky", emptyList()) } returns true

        assertEquals(TemplateWriteResult.Updated, service.update(teacher, 10, "Hodnocení výuky", emptyList()))
        // Stored questions may be unreadable; overwriting must still work.
        coVerify(exactly = 0) { repository.findById(any(), any()) }
    }

    @Test
    fun updateRejectsNameOfAnotherTemplate() = runBlocking {
        coEvery { repository.existsByName(teacher, "Jiná šablona", 10) } returns true

        assertEquals(TemplateWriteResult.DuplicateName, service.update(teacher, 10, "Jiná šablona", questions))
        coVerify(exactly = 0) { repository.update(any(), any(), any(), any()) }
    }

    @Test
    fun updateRejectsInvalidInputBeforeTouchingRepository() = runBlocking {
        assertEquals(TemplateWriteResult.Invalid, service.update(teacher, 10, "", questions))
        coVerify(exactly = 0) { repository.existsByName(any(), any(), any()) }
        coVerify(exactly = 0) { repository.update(any(), any(), any(), any()) }
    }

    @Test
    fun readsAndDeletesPassTheScopeThrough() = runBlocking {
        coEvery { repository.findAll(teacher) } returns listOf(TemplateSummary(10, "Hodnocení výuky"))
        coEvery { repository.findById(TemplateScope.Global, 10) } returns null
        coEvery { repository.delete(teacher, 10) } returns true

        assertEquals(listOf(TemplateSummary(10, "Hodnocení výuky")), service.findAll(teacher))
        assertEquals(null, service.findById(TemplateScope.Global, 10))
        assertEquals(true, service.delete(teacher, 10))
    }
}
