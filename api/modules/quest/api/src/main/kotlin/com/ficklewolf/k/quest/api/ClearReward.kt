package com.ficklewolf.k.quest.api

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId
import com.ficklewolf.k.shared.kernel.Stat

data class ClearReward(
    val level: Int,
    val isLevelUp: Boolean,
    val fudaGained: Int,
    val recruitedCharacterId: CharacterId?,
    val duplicate: Duplicate?,
    val items: List<Item>,
) {
    data class Duplicate(
        val characterId: CharacterId,
        val stat: Stat,
    )

    data class Item(
        val itemId: ItemId,
        val count: Int,
    )
}
