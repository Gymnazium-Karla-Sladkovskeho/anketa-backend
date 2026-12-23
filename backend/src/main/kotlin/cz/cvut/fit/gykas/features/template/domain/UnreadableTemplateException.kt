package cz.cvut.fit.gykas.features.template.domain

class UnreadableTemplateException(templateId: Int) :
    IllegalStateException("Template $templateId has unreadable questions")
