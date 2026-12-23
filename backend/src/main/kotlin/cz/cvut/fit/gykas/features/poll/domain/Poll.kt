package cz.cvut.fit.gykas.features.poll.domain

import cz.cvut.fit.gykas.features.question.domain.Question
import java.util.Date

data class Poll(val name: String, val from: Date, val to: Date, val questions: List<Question>)