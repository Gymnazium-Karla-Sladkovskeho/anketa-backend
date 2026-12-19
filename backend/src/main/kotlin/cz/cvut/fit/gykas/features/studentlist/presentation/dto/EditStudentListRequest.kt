package cz.cvut.fit.gykas.features.studentlist.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class EditStudentListRequest(val name: String?, val students: List<Int>)
