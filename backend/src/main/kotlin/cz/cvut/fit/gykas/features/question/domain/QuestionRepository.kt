package cz.cvut.fit.gykas.features.question.domain

import kotlin.reflect.KClass

interface QuestionRepository {
    suspend fun findById(id: Int): Question?

    suspend fun create(pollId: Int,
                       name: String,
                       isMandatory: Boolean,
                       type: KClass<out Question>,
                       choices: List<String>): Question

    suspend fun delete(questionId: Int): Boolean
}