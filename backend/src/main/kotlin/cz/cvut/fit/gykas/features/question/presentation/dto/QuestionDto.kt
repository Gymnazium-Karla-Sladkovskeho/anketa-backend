package cz.cvut.fit.gykas.features.question.presentation.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed class QuestionDto {
    abstract val name: String
    abstract val mandatory: Boolean

    @Serializable
    @SerialName("OPEN")
    data class Open(override val name: String, @EncodeDefault override val mandatory: Boolean = false) : QuestionDto()

    @Serializable
    @SerialName("CLOSE")
    data class Close(
        override val name: String,
        val choices: List<ChoiceDto>,
        @EncodeDefault override val mandatory: Boolean = false,
    ) : QuestionDto()

    @Serializable
    @SerialName("NUMERIC")
    data class Numeric(override val name: String,
                       @EncodeDefault override val mandatory: Boolean = false) : QuestionDto()
}
