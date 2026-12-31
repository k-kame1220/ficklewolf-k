package com.ficklewolf.k.quest.application

import com.ficklewolf.k.quest.api.ClearReward
import com.ficklewolf.k.quest.api.QuestApi
import com.ficklewolf.k.quest.domain.GrantedReward
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.QuestId

fun questApi(questService: QuestService): QuestApi = DefaultQuestApi(questService)

internal class DefaultQuestApi(
    private val questService: QuestService,
) : QuestApi {
    override fun clear(
        playerId: PlayerId,
        questId: QuestId,
    ): ClearReward = questService.clearQuest(playerId, questId).toClearReward()
}

private fun GrantedReward.toClearReward(): ClearReward =
    ClearReward(
        level = level,
        isLevelUp = isLevelUp,
        fudaGained = fudaGained,
        recruitedCharacterId = recruitedCharacterId,
        duplicate = duplicate?.let { ClearReward.Duplicate(it.characterId, it.stat) },
        items = listOfNotNull(drop?.let { ClearReward.Item(it.itemId, it.count) }),
    )
