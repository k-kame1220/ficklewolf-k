package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.ItemId

data class ItemDrop(
    val itemId: ItemId,
    val count: Int,
) {
    init {
        require(count > 0) { "drop count must be positive: $count" }
    }
}
