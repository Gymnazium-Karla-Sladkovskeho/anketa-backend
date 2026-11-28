package cz.cvut.fit.gykas.features.studentlist.presentation.dto

import cz.cvut.fit.gykas.features.student.presentation.dto.toStudentResponse
import cz.cvut.fit.gykas.features.studentlist.domain.ExplicitStudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListWithStudents

fun StudentList.toCreateStudentResponse() = CreateStudentListResponse(id, name)

fun ExplicitStudentList.toStudentListReponse() = StudentListResponse(id, name)

fun StudentListWithStudents.toStudentListReponse() =
    StudentListWithStudentsResponse(id, name, students.map { it.toStudentResponse() })