package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId
import kotlin.random.Random

data class QuestReward(
    val recruit: CharacterId?,
    val drop: ItemId?,
) {
    fun draw(
        isFirstClear: Boolean,
        config: QuestConfig,
        random: Random,
    ): DrawnReward {
        val recruitRate = if (isFirstClear) config.firstClearRecruitRate else config.repeatRecruitRate
        val recruited = recruit?.takeIf { random.nextDouble() < recruitRate }
        val dropCount = drop?.let { random.nextInt(config.weatherItemDropMin, config.weatherItemDropMax + 1) } ?: 0
        return DrawnReward(recruited, drop?.takeIf { dropCount > 0 }, dropCount)
    }
}
