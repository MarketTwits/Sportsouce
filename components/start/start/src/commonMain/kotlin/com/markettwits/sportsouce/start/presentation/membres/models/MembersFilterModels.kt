package com.markettwits.sportsouce.start.presentation.membres.models

import kotlinx.serialization.Serializable

// A display name can cover several server distances. Archive entries only have names.
@Serializable
data class MembersDistance(val title: String, val ids: List<Int> = emptyList())

@Serializable
sealed interface MembersFilterItem {
    val title: String

    @Serializable
    data class Selected(override val title: String) : MembersFilterItem

    @Serializable
    data class Base(override val title: String) : MembersFilterItem
}

@Serializable
data class MembersFilterGroup(
    val title: String,
    val items: List<MembersFilterItem>,
)
