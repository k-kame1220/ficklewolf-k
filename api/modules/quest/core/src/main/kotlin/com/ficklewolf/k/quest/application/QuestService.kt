package com.ficklewolf.k.quest.application

import com.ficklewolf.k.character.api.AcquireCharacterResult
import com.ficklewolf.k.character.api.CharacterApi
import com.ficklewolf.k.item.api.ItemApi
import com.ficklewolf.k.player.api.PlayerApi
import com.ficklewolf.k.quest.domain.AvailableQuest
import com.ficklewolf.k.quest.domain.GrantedReward
import com.ficklewolf.k.quest.domain.QuestClear
import com.ficklewolf.k.quest.domain.QuestConfig
import com.ficklewolf.k.quest.domain.QuestKind
import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.QuestId
import com.ficklewolf.k.shared.kernel.TransactionRunner
import com.ficklewolf.k.weather.api.WeatherApi
import java.time.Clock
import kotlin.random.Random

data class ClearQuestResult(
    val clear: QuestClear,
    val reward: GrantedReward,
)

interface QuestService {
    fun listAvailableQuests(playerId: PlayerId): List<AvailableQuest>

    fun clearQuest(
        playerId: PlayerId,
        questId: QuestId,
    ): ClearQuestResult
}

fun questService(
    playerApi: PlayerApi,
    characterApi: CharacterApi,
    itemApi: ItemApi,
    weatherApi: WeatherApi,
    questRepository: QuestRepository,
    questClearRepository: QuestClearRepository,
    questConfigRepository: QuestConfigRepository,
    transaction: TransactionRunner,
    clock: Clock,
    random: Random,
): QuestService =
    DefaultQuestService(
        playerApi,
        characterApi,
        itemApi,
        weatherApi,
        questRepository,
        questClearRepository,
        questConfigRepository,
        transaction,
        clock,
        random,
    )

internal class DefaultQuestService(
    private val playerApi: PlayerApi,
    private val characterApi: CharacterApi,
    private val itemApi: ItemApi,
    private val weatherApi: WeatherApi,
    private val questRepository: QuestRepository,
    private val questClearRepository: QuestClearRepository,
    private val questConfigRepository: QuestConfigRepository,
    private val transaction: TransactionRunner,
    private val clock: Clock,
    private val random: Random,
) : QuestService {
    override fun listAvailableQuests(playerId: PlayerId): List<AvailableQuest> {
        val level = playerApi.find(playerId)?.level ?: error("player not found: ${playerId.value}")
        val todayWeatherId = weatherApi.getToday().id
        val quests = questRepository.listAll()
        val clears = questClearRepository.listByPlayerId(playerId).map { it.questId }.toSet()
        val mains = quests.filter { it.kind == QuestKind.Main && it.order <= level }.sortedBy { it.order }
        val weathers =
            quests.filter {
                val kind = it.kind
                kind is QuestKind.Weather && kind.weatherId == todayWeatherId
            }
        return (mains + weathers).map { AvailableQuest(it, isCleared = clears.contains(it.id)) }
    }

    override fun clearQuest(
        playerId: PlayerId,
        questId: QuestId,
    ): ClearQuestResult =
        transaction.run {
            val quest =
                questRepository.listAll().find { it.id == questId } ?: error(
                    "quest not found: ${questId.value}",
                )
            val clear =
                questClearRepository.findByPlayerIdAndQuestId(playerId, questId)?.recordClear()
                    ?: QuestClear.first(playerId, questId, clock.instant())
            questClearRepository.save(clear)

            val config = questConfigRepository.load()
            val levelReward = if (quest.levelsUpOn(clear)) grantLevelUp(playerId, config) else keepLevel(playerId)

            val drawn = quest.rewards.draw(clear.isFirstClear, config, random)
            val recruitReward = drawn.recruit?.let { grantRecruit(playerId, it) } ?: RecruitReward()
            drawn.drop?.let { itemApi.acquire(playerId, it, drawn.dropCount) }

            val reward =
                GrantedReward(
                    level = levelReward.level,
                    isLevelUp = levelReward.isLevelUp,
                    fudaGained = levelReward.fudaGained,
                    recruitedCharacterId = recruitReward.recruitedCharacterId,
                    duplicate = recruitReward.duplicate,
                    drop = drawn.drop,
                    dropCount = drawn.dropCount,
                )

            ClearQuestResult(clear, reward)
        }

    private fun grantRecruit(
        playerId: PlayerId,
        characterId: CharacterId,
    ): RecruitReward =
        when (val result = characterApi.acquire(playerId, characterId)) {
            AcquireCharacterResult.Recruited -> {
                RecruitReward(recruitedCharacterId = characterId)
            }

            is AcquireCharacterResult.Duplicated -> {
                RecruitReward(duplicate = result.stat?.let { GrantedReward.Duplicate(characterId, it) })
            }
        }

    private fun grantLevelUp(
        playerId: PlayerId,
        config: QuestConfig,
    ): LevelReward {
        val level = playerApi.levelUp(playerId).level
        val fuda = config.fudaForLevel(level)
        if (fuda > 0) playerApi.addFuda(playerId, fuda)
        return LevelReward(level, isLevelUp = true, fudaGained = fuda)
    }

    private fun keepLevel(playerId: PlayerId): LevelReward {
        val level = playerApi.find(playerId)?.level ?: error("player not found: ${playerId.value}")
        return LevelReward(level, isLevelUp = false, fudaGained = 0)
    }

    private data class LevelReward(
        val level: Int,
        val isLevelUp: Boolean,
        val fudaGained: Int,
    )

    private data class RecruitReward(
        val recruitedCharacterId: CharacterId? = null,
        val duplicate: GrantedReward.Duplicate? = null,
    )
}
