package cz.cvut.fit.gykas.features.template.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class TemplateSummaryResponse(val id: Int, val name: String)
