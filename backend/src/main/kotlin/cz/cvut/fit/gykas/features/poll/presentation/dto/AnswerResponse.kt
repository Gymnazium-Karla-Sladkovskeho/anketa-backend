package cz.cvut.fit.gykas.features.poll.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class AnswerResponse(val answers: List<AnswerValueDto?>)