package cz.cvut.fit.gykas.features.studentlist.presentation.dto

import cz.cvut.fit.gykas.features.student.presentation.dto.StudentResponse
import kotlinx.serialization.Serializable

@Serializable
data class StudentListWithStudentsResponse(val id: Int, val name: String?, val students: List<StudentResponse>)
