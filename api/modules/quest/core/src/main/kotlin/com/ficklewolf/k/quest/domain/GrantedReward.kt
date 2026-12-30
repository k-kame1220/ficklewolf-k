package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId
import com.ficklewolf.k.shared.kernel.Stat

data class GrantedReward(
    val level: Int,
    val isLevelUp: Boolean,
    val fudaGained: Int,
    val recruitedCharacterId: CharacterId?,
    val duplicate: Duplicate?,
    val drop: ItemId?,
    val dropCount: Int,
) {
    data class Duplicate(
        val characterId: CharacterId,
        val stat: Stat,
    )
}
