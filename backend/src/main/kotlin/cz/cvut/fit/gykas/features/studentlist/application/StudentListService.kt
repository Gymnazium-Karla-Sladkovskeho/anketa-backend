package cz.cvut.fit.gykas.features.studentlist.application

import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository

class StudentListService(private val studentListRepository: StudentListRepository) {
    suspend fun findAllOfPollCreator(pollCreatorId: Int) =
        studentListRepository.findAllOfPollCreator(pollCreatorId)

    suspend fun findByIdOfPollCreator(pollCreatorId: Int, id: Int) =
        studentListRepository.findByIdOfPollCreator(pollCreatorId, id)

    suspend fun deleteOfPollCreator(pollCreatorId: Int, id: Int) =
        studentListRepository.deleteOfPollCreator(pollCreatorId, id)

    suspend fun createOfPollCreator(pollCreatorId: Int, name: String?, studentIds: List<Int>) =
        studentListRepository.createOfPollCreator(pollCreatorId, name, studentIds)

    suspend fun updateOfPollCreator(pollCreatorId: Int, id: Int, name: String?, studentIds: List<Int>): Boolean {
        val list = studentListRepository.findByIdOfPollCreator(pollCreatorId, id) ?: return false

        val newName = name?.trim().let { if (list.name != it) it else null }

        if (newName == "") {
            return false
        }

        if (name != null && studentListRepository.findByNameOfPollCreator(pollCreatorId, name) != null) {
            return false
        }

        val newList = studentIds.let { if (list.students.map { it.id } != it) it else null }

        return studentListRepository.updateOfPollCreator(pollCreatorId, id, newName, newList) != null
    }
}