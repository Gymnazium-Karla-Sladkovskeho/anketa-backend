package cz.cvut.fit.gykas.features.template.domain

sealed interface TemplateScope {
    data class Personal(val ownerId: Int) : TemplateScope

    data object Global : TemplateScope
}
