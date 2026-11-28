package cz.cvut.fit.gykas.features.studentlist.application

import cz.cvut.fit.gykas.features.studentlist.domain.StudentList
import cz.cvut.fit.gykas.features.studentlist.domain.StudentListRepository

class StudentListService(private val studentListRepository: StudentListRepository) {
    suspend fun findAllOfPollCreator(pollCreatorId: Int) =
        studentListRepository.findAllOfPollCreator(pollCreatorId)

    suspend fun findByIdOfPollCreator(pollCreatorId: Int, id: Int) =
        studentListRepository.findByIdOfPollCreator(pollCreatorId, id)

    suspend fun deleteOfPollCreator(pollCreatorId: Int, id: Int) =
        studentListRepository.deleteOfPollCreator(pollCreatorId, id)

    suspend fun createOfPollCreator(pollCreatorId: Int, name: String?, studentIds: List<Int>): StudentList? {
        val normalizedName = name?.trim()
        if (normalizedName != null && (normalizedName.isEmpty() ||
                    studentListRepository.findByNameOfPollCreator(pollCreatorId, normalizedName) != null)) {
            return null
        }

        return studentListRepository.createOfPollCreator(pollCreatorId, normalizedName, studentIds)
    }

    suspend fun updateOfPollCreator(pollCreatorId: Int, id: Int, name: String?, studentIds: List<Int>): Boolean {
        val normalizedName = name?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val list = studentListRepository.findByIdOfPollCreator(pollCreatorId, id) ?: return false

        val existing = studentListRepository.findByNameOfPollCreator(pollCreatorId, normalizedName)
        if (existing != null && existing.id != id) {
            return false
        }

        val newName = normalizedName.takeIf { list.name != it }

        val newList = studentIds.let { if (list.students.map { it.id } != it) it else null }

        return studentListRepository.updateOfPollCreator(pollCreatorId, id, newName, newList) != null
    }
}