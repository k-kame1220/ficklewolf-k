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
        return DrawnReward(recruited, drop?.let { drawItem(it, config, random) })
    }

    private fun drawItem(
        itemId: ItemId,
        config: QuestConfig,
        random: Random,
    ): ItemDrop? {
        val count = random.nextInt(config.weatherItemDropMin, config.weatherItemDropMax + 1)
        return if (count > 0) ItemDrop(itemId, count) else null
    }
}
