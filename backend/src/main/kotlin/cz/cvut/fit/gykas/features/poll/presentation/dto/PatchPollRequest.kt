package cz.cvut.fit.gykas.features.poll.presentation.dto

import cz.cvut.fit.gykas.features.question.presentation.dto.QuestionDto
import kotlinx.datetime.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

@Serializable
data class PatchPollRequest(@EncodeDefault val name: String? = null,
                            @EncodeDefault val to: LocalDate? = null,
                            @EncodeDefault val studentList: Int? = null,
                            @EncodeDefault val questions: List<QuestionDto>? = null)