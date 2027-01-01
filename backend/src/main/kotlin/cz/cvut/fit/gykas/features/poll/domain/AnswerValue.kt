package cz.cvut.fit.gykas.features.poll.domain

sealed interface AnswerValue {
    @JvmInline
    value class IntVal(val value: Int) : AnswerValue

    @JvmInline
    value class StringVal(val value: String) : AnswerValue

    companion object {
        const val MAX_OPEN_ANSWER_LENGTH = 2000
    }
}