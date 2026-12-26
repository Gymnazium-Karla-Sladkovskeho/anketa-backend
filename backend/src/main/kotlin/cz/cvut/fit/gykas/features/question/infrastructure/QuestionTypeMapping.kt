package cz.cvut.fit.gykas.features.question.infrastructure

import cz.cvut.fit.gykas.features.question.domain.Question
import kotlin.reflect.KClass

private val typeDict = mapOf(
    0 to Question.Open::class,
    1 to Question.Close::class,
    2 to Question.Numeric::class
)

fun mapToDomainType(type: Int) =
    typeDict[type] ?: throw IllegalArgumentException("Question type $type is not supported")


fun mapToInfraType(question: KClass<out Question>) =
    typeDict.entries.associate { (key, value) -> value to key }.getValue(question)
