package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId

data class DrawnReward(
    val recruit: CharacterId?,
    val drop: ItemId?,
    val dropCount: Int,
)
