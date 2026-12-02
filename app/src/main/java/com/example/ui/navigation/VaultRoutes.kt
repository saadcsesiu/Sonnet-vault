package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface VaultRoute {
    @Serializable
    data object Home : VaultRoute

    @Serializable
    data object Documents : VaultRoute

    @Serializable
    data object Settings : VaultRoute

    @Serializable
    data class DocumentDetail(val documentId: String) : VaultRoute

    @Serializable
    data class DocumentEdit(
        val documentId: String? = null,
        val initialCategoryKey: String? = null,
    ) : VaultRoute

    @Serializable
    data object About : VaultRoute
}
