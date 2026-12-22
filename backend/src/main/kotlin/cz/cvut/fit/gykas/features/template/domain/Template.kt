package cz.cvut.fit.gykas.features.template.domain

import cz.cvut.fit.gykas.features.question.domain.Question

data class Template(
    val id: Int,
    val creatorId: Int,
    val name: String,
    val isGlobal: Boolean,
    val questions: List<Question>,
) {
    companion object {
        const val MAX_NAME_LENGTH = 200
        const val MAX_QUESTIONS = 100
    }
}
