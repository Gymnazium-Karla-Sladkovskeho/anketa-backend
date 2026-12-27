package cz.cvut.fit.gykas.features.poll.unit

import cz.cvut.fit.gykas.features.poll.presentation.dto.AnswerValueDto
import cz.cvut.fit.gykas.features.poll.presentation.dto.CreateAnswerRequest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateAnswerRequestTests {
    @Test
    fun decodesTextNumberAndNull() {
        assertEquals(
            CreateAnswerRequest(listOf(AnswerValueDto.StringVal("42"), null, AnswerValueDto.IntVal(3))),
            Json.decodeFromString<CreateAnswerRequest>("""{"answers": ["42", null, 3]}""")
        )
    }
}
