package cz.cvut.fit.gykas.features.studentlist.domain

import cz.cvut.fit.gykas.features.student.domain.Student

data class StudentListWithStudents(val id: Int, val name: String?, val students: List<Student>)
