package cz.cvut.fit.gykas.features.studentlist.domain

enum class DeleteStudentListResult { DELETED, NOT_FOUND, IN_USE }

interface StudentListRepository {
    suspend fun findAllOfPollCreator(pollCreatorId: Int): Array<ExplicitStudentList>
    suspend fun findByNameOfPollCreator(pollCreatorId: Int, name: String): StudentList?
    suspend fun findByIdOfPollCreator(pollCreatorId: Int, id: Int): StudentListWithStudents?
    suspend fun createOfPollCreator(pollCreatorId: Int, name: String?, studentIds: List<Int>): StudentList
    suspend fun updateOfPollCreator(pollCreatorId: Int, id: Int, name: String?, studentIds: List<Int>?): StudentList?
    suspend fun deleteOfPollCreator(pollCreatorId: Int, id: Int): DeleteStudentListResult
}