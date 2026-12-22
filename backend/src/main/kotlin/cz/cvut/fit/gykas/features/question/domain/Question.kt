package cz.cvut.fit.gykas.features.question.domain

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
sealed class Question {
    abstract val name: String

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

fun String.normalizedText(maxLength: Int): String? =
    trim().takeIf { text ->
        text.isNotEmpty() && text.length <= maxLength && text.codePoints().noneMatch(::isForbiddenCodePoint)
    }

// codePoints() merges valid surrogate pairs, so any SURROGATE left over is unpaired.
private fun isForbiddenCodePoint(codePoint: Int) =
    Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.SURROGATE.toInt()

fun Question.normalized(): Question? {
    val name = name.normalizedText(Question.MAX_NAME_LENGTH) ?: return null

    return when (this) {
        is Question.Open -> copy(name = name)
        is Question.Numeric -> copy(name = name)
        is Question.Close -> {
            if (choices.size !in 1..Question.MAX_CHOICES) return null
            val choices = choices.map {
                Choice(it.name.normalizedText(Question.MAX_CHOICE_LENGTH) ?: return null)
            }
            copy(name = name, choices = choices)
        }
    }
}

fun List<Question>.normalized(): List<Question>? =
    map { it.normalized() ?: return null }
