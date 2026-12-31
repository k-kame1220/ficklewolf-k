package com.ficklewolf.k.quest.application

import com.ficklewolf.k.quest.api.ClearReward
import com.ficklewolf.k.quest.domain.AvailableQuest
import com.ficklewolf.k.quest.domain.GrantedReward
import com.ficklewolf.k.quest.domain.ItemDrop
import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.QuestId
import com.ficklewolf.k.shared.kernel.Stat
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class QuestApiTest {
    private val cleared = mutableListOf<Pair<PlayerId, QuestId>>()

    /** 何も増えなかったときの報酬 */
    private val emptyReward =
        GrantedReward(
            level = 1,
            isLevelUp = false,
            fudaGained = 0,
            recruitedCharacterId = null,
            duplicate = null,
            drop = null,
        )

    private var reward = emptyReward

    private val questService =
        object : QuestService {
            override fun listAvailableQuests(playerId: PlayerId): List<AvailableQuest> = error("使わない")

            override fun clearQuest(
                playerId: PlayerId,
                questId: QuestId,
            ): GrantedReward {
                cleared += playerId to questId
                return reward
            }
        }

    private val api = questApi(questService)

    private val player = PlayerId(UUID.randomUUID())

    @Test
    fun `クリアを知らせると、そのプレイヤーとクエストでクリアを記録する`() {
        api.clear(player, QuestId("main-a"))

        assertEquals(listOf(player to QuestId("main-a")), cleared)
    }

    @Test
    fun `Lv・お札・仲間を、外向けの形で返す`() {
        reward =
            emptyReward.copy(
                level = 2,
                isLevelUp = true,
                fudaGained = 3,
                recruitedCharacterId = CharacterId("a"),
            )

        assertEquals(
            ClearReward(
                level = 2,
                isLevelUp = true,
                fudaGained = 3,
                recruitedCharacterId = CharacterId("a"),
                duplicate = null,
                items = emptyList(),
            ),
            api.clear(player, QuestId("main-a")),
        )
    }

    @Test
    fun `被りとアイテムを、外向けの形で返す`() {
        reward =
            emptyReward.copy(
                duplicate = GrantedReward.Duplicate(CharacterId("a"), Stat.DEFENCE),
                drop = ItemDrop(ItemId("moon-attack"), 2),
            )

        val result = api.clear(player, QuestId("main-a"))

        assertEquals(ClearReward.Duplicate(CharacterId("a"), Stat.DEFENCE), result.duplicate)
        assertEquals(listOf(ClearReward.Item(ItemId("moon-attack"), 2)), result.items)
    }
}
