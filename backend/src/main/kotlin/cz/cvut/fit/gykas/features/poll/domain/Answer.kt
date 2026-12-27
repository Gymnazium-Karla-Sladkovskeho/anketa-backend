package cz.cvut.fit.gykas.features.poll.domain

/** One student's answers in the order of the poll's questions; null marks a skipped optional question. */
data class Answer(val answers: List<AnswerValue?>)

