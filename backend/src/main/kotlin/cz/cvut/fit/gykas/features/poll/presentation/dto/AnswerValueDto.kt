package cz.cvut.fit.gykas.features.poll.presentation.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull

@Serializable(with = AnswerValueDtoSerializer::class)
sealed interface AnswerValueDto {
    @JvmInline
    value class IntVal(val value: Int) : AnswerValueDto

    @JvmInline
    value class StringVal(val value: String) : AnswerValueDto
}

object AnswerValueDtoSerializer : KSerializer<AnswerValueDto> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("AnswerValue", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): AnswerValueDto {
        val jsonDecoder = decoder as? JsonDecoder
            ?: throw SerializationException("JSON expected")

        val element = jsonDecoder.decodeJsonElement()
        if (element !is JsonPrimitive) {
            throw SerializationException("String or int expected, but got: $element instead")
        }

        return when {
            !element.isString && element.intOrNull != null -> AnswerValueDto.IntVal(element.int)
            element.isString -> AnswerValueDto.StringVal(element.content)
            else -> throw SerializationException("Bad type: $element")
        }
    }

    override fun serialize(encoder: Encoder, value: AnswerValueDto) {
        when (value) {
            is AnswerValueDto.IntVal -> encoder.encodeInt(value.value)
            is AnswerValueDto.StringVal -> encoder.encodeString(value.value)
        }
    }
} // copypasted shit