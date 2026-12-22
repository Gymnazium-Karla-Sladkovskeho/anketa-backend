package cz.cvut.fit.gykas.features.template.presentation.dto

import cz.cvut.fit.gykas.features.template.domain.Template
import cz.cvut.fit.gykas.features.template.domain.TemplateSummary

fun Template.toTemplateResponse() = TemplateResponse(id, name, questions)

fun Template.toTemplateSummaryResponse() = TemplateSummaryResponse(id, name)

fun TemplateSummary.toTemplateSummaryResponse() = TemplateSummaryResponse(id, name)
