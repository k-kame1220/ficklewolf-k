package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.CharacterId

data class DrawnReward(
    val recruit: CharacterId?,
    val drop: ItemDrop?,
)
