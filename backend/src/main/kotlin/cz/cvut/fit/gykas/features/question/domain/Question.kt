package cz.cvut.fit.gykas.features.question.domain

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A question as clients send and receive it, shared by templates and polls (ADR-0004).
 * The JSON discriminator is the `type` field: `OPEN`, `CLOSE` or `NUMERIC`.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
sealed class Question {
    abstract val name: String

    /** Whether a respondent must answer the question; `false` when omitted, always sent back. */
    abstract val mandatory: Boolean

    @Serializable
    @SerialName("OPEN")
    data class Open(
        override val name: String,
        @EncodeDefault override val mandatory: Boolean = false,
    ) : Question()

    @Serializable
    @SerialName("CLOSE")
    data class Close(
        override val name: String,
        val choices: List<Choice>,
        @EncodeDefault override val mandatory: Boolean = false,
    ) : Question()

    @Serializable
    @SerialName("NUMERIC")
    data class Numeric(
        override val name: String,
        @EncodeDefault override val mandatory: Boolean = false,
    ) : Question()

    companion object {
        const val MAX_NAME_LENGTH = 1000
        const val MAX_CHOICES = 50
        const val MAX_CHOICE_LENGTH = 200
    }
}

@Serializable
data class Choice(val name: String)

/**
 * Trims [this] and returns it when it is usable as a name or label: not blank, at most
 * [maxLength] characters, no control characters (NUL breaks PostgreSQL) and no broken
 * UTF-16 surrogates (stored as "?" otherwise). Returns `null` otherwise.
 */
fun String.normalizedText(maxLength: Int): String? {
    val text = trim()
    if (text.isEmpty() || text.length > maxLength) return null
    if (text.any { it.isISOControl() }) return null

    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c.isHighSurrogate()) {
            if (i + 1 >= text.length || !text[i + 1].isLowSurrogate()) return null
            i += 2
            continue
        }
        if (c.isLowSurrogate()) return null
        i++
    }
    return text
}

/**
 * Trims all texts and checks the question: a valid name and, for a closed question,
 * 1..[Question.MAX_CHOICES] valid choices. Returns `null` when the question is invalid.
 */
fun Question.normalized(): Question? {
    val name = name.normalizedText(Question.MAX_NAME_LENGTH) ?: return null

    return when (this) {
        is Question.Open -> copy(name = name)
        is Question.Numeric -> copy(name = name)
        is Question.Close -> {
            if (choices.isEmpty() || choices.size > Question.MAX_CHOICES) return null
            val choices = choices.map {
                Choice(it.name.normalizedText(Question.MAX_CHOICE_LENGTH) ?: return null)
            }
            copy(name = name, choices = choices)
        }
    }
}

/** [normalized] for every question; `null` when any of them is invalid. */
fun List<Question>.normalized(): List<Question>? =
    map { it.normalized() ?: return null }
