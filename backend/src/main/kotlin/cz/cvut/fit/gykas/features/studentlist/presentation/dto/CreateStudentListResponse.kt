package cz.cvut.fit.gykas.features.studentlist.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateStudentListResponse(val id: Int, val name: String?)
