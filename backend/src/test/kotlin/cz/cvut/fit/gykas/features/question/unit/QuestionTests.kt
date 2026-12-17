package cz.cvut.fit.gykas.features.question.unit

import cz.cvut.fit.gykas.features.question.domain.Choice
import cz.cvut.fit.gykas.features.question.domain.Question
import cz.cvut.fit.gykas.features.question.domain.normalized
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class QuestionTests {
    // Same settings as the API (core/plugins/Serialization.kt).
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json { namingStrategy = JsonNamingStrategy.SnakeCase }

    @Test
    fun decodesAllTypesAndDefaultsMandatoryToFalse() {
        val questions = json.decodeFromString<List<Question>>(
            """
            [
              {"type": "OPEN", "name": "Co se ti líbilo?"},
              {"type": "CLOSE", "name": "Tempo", "choices": [{"name": "pomalé"}, {"name": "rychlé"}], "mandatory": true},
              {"type": "NUMERIC", "name": "Známka"}
            ]
            """
        )

        assertEquals(
            listOf(
                Question.Open("Co se ti líbilo?"),
                Question.Close("Tempo", listOf(Choice("pomalé"), Choice("rychlé")), mandatory = true),
                Question.Numeric("Známka"),
            ),
            questions
        )
    }

    @Test
    fun encodesTypeAndMandatoryEvenWhenFalse() {
        val encoded = json.parseToJsonElement(json.encodeToString<List<Question>>(listOf(Question.Open("Otázka"))))
        val question = encoded.jsonArray.single().jsonObject

        assertEquals("OPEN", question["type"]?.jsonPrimitive?.content)
        assertEquals("false", question["mandatory"]?.jsonPrimitive?.content)
    }

    @Test
    fun rejectsUnknownType() {
        assertFailsWith<SerializationException> {
            json.decodeFromString<List<Question>>("""[{"type": "INVALID", "name": "X"}]""")
        }
    }

    @Test
    fun normalizedTrimsTexts() {
        assertEquals(
            Question.Close("Tempo", listOf(Choice("pomalé")), mandatory = true),
            Question.Close("  Tempo ", listOf(Choice(" pomalé ")), mandatory = true).normalized()
        )
    }

    @Test
    fun normalizedRejectsBlankNameAndBadChoices() {
        assertNull(Question.Open("   ").normalized())
        assertNull(Question.Close("Tempo", emptyList()).normalized())
        assertNull(Question.Close("Tempo", listOf(Choice("ok"), Choice("  "))).normalized())
    }

    @Test
    fun normalizedRejectsControlCharactersAndBrokenUnicode() {
        assertNull(Question.Open("Otázka\u0000").normalized())
        assertNull(Question.Open("Řádek\nřádek").normalized())
        assertNull(Question.Open("\ud800").normalized())
        assertNull(Question.Open("x\udc00").normalized())
        assertNull(Question.Close("Tempo", listOf(Choice("ok\u0007"))).normalized())
        // A valid surrogate pair (emoji) is fine.
        assertEquals(Question.Open("Nálada 😀"), Question.Open("Nálada 😀").normalized())
    }

    @Test
    fun normalizedEnforcesLengthAndChoiceLimits() {
        assertEquals(
            Question.Open("a".repeat(Question.MAX_NAME_LENGTH)),
            Question.Open("a".repeat(Question.MAX_NAME_LENGTH)).normalized()
        )
        assertNull(Question.Open("a".repeat(Question.MAX_NAME_LENGTH + 1)).normalized())
        assertNull(Question.Close("Tempo", listOf(Choice("a".repeat(Question.MAX_CHOICE_LENGTH + 1)))).normalized())
        assertNull(Question.Close("Tempo", List(Question.MAX_CHOICES + 1) { Choice("$it") }).normalized())
    }

    @Test
    fun normalizedListFailsWhenAnyQuestionIsInvalid() {
        assertNull(listOf(Question.Open("ok"), Question.Numeric("")).normalized())
        assertEquals(emptyList(), emptyList<Question>().normalized())
    }
}
