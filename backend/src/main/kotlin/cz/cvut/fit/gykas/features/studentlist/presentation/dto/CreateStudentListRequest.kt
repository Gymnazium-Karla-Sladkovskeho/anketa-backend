package cz.cvut.fit.gykas.features.studentlist.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateStudentListRequest(val name: String? = null, val students: List<Int>)
