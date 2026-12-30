package com.ficklewolf.k.quest.application

import com.ficklewolf.k.character.api.AcquireCharacterResult
import com.ficklewolf.k.character.api.CharacterApi
import com.ficklewolf.k.item.api.ConsumeResult
import com.ficklewolf.k.item.api.ItemApi
import com.ficklewolf.k.player.api.CreatePlayerResult
import com.ficklewolf.k.player.api.PlayerApi
import com.ficklewolf.k.player.api.PlayerSummary
import com.ficklewolf.k.quest.domain.GrantedReward
import com.ficklewolf.k.quest.domain.Quest
import com.ficklewolf.k.quest.domain.QuestClear
import com.ficklewolf.k.quest.domain.QuestConfig
import com.ficklewolf.k.quest.domain.QuestKind
import com.ficklewolf.k.quest.domain.QuestReward
import com.ficklewolf.k.quest.domain.QuestStage
import com.ficklewolf.k.shared.kernel.Attribute
import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.EnemyAction
import com.ficklewolf.k.shared.kernel.ItemId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.QuestId
import com.ficklewolf.k.shared.kernel.Stat
import com.ficklewolf.k.shared.kernel.Stats
import com.ficklewolf.k.shared.kernel.TransactionRunner
import com.ficklewolf.k.shared.kernel.WeatherId
import com.ficklewolf.k.weather.api.TodayWeatherSummary
import com.ficklewolf.k.weather.api.WeatherApi
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuestServiceTest {
    private val player = PlayerId(UUID.randomUUID())
    private var level = 1
    private var fuda = 0

    private val playerApi =
        object : PlayerApi {
            override fun find(id: PlayerId): PlayerSummary? = if (id == player) summary() else null

            override fun create(name: String): CreatePlayerResult = error("使わない")

            override fun levelUp(id: PlayerId): PlayerSummary {
                level += 1
                return summary()
            }

            override fun addFuda(
                id: PlayerId,
                amount: Int,
            ): PlayerSummary {
                fuda += amount
                return summary()
            }

            private fun summary(): PlayerSummary = PlayerSummary(player, "ゲスト", level, fuda, CharacterId("zero"))
        }

    private val recruited = mutableListOf<CharacterId>()

    /** 被りで上がるステータス（全部上限なら null） */
    private var duplicatedStat: Stat? = Stat.DEFENCE

    /** 渡されたキャラを覚えておく。1 回目は仲間、2 回目からは被り */
    private val characterApi =
        object : CharacterApi {
            override fun owns(
                playerId: PlayerId,
                characterId: CharacterId,
            ): Boolean = error("使わない")

            override fun acquire(
                playerId: PlayerId,
                characterId: CharacterId,
            ): AcquireCharacterResult {
                val isOwned = characterId in recruited
                recruited += characterId
                return if (isOwned) {
                    AcquireCharacterResult.Duplicated(duplicatedStat)
                } else {
                    AcquireCharacterResult.Recruited
                }
            }

            override fun getStarterId(): CharacterId = error("使わない")
        }

    private val dropped = mutableListOf<Pair<ItemId, Int>>()

    /** もらったアイテムと個数を覚えておく */
    private val itemApi =
        object : ItemApi {
            override fun consume(
                playerId: PlayerId,
                attribute: Attribute,
                counts: Stats,
            ): ConsumeResult = error("使わない")

            override fun acquire(
                playerId: PlayerId,
                itemId: ItemId,
                count: Int,
            ) {
                dropped += itemId to count
            }

            override fun acquireStarter(playerId: PlayerId) = error("使わない")
        }

    /** 仲間の判定に使う値（0.2 以上なら 2 回目のクリアでは仲間にならない） */
    private var nextDouble = 0.0

    /** アイテムの個数 */
    private var nextInt = 2

    private val random =
        object : Random() {
            override fun nextBits(bitCount: Int): Int = error("使わない")

            override fun nextDouble(): Double = nextDouble

            override fun nextInt(
                from: Int,
                until: Int,
            ): Int = nextInt
        }

    private var todayWeatherId = WeatherId("cloudy")

    private val weatherApi =
        object : WeatherApi {
            override fun getToday(): TodayWeatherSummary =
                TodayWeatherSummary(todayWeatherId, Attribute.MOON, Stats.ZERO)
        }

    /** わざと order の順にしない（並べるのは Service の仕事） */
    private val masters =
        listOf(
            quest("main-c", 3, QuestKind.Main),
            quest("main-a", 1, QuestKind.Main, QuestReward(recruit = CharacterId("a"), drop = null)),
            quest("event-w", 1, QuestKind.Event),
            quest("weather-sunny", 1, QuestKind.Weather(WeatherId("sunny"))),
            quest("main-b", 2, QuestKind.Main),
            quest(
                "weather-cloudy",
                2,
                QuestKind.Weather(WeatherId("cloudy")),
                QuestReward(recruit = null, drop = ItemId("moon-attack")),
            ),
        )

    private val questRepository =
        object : QuestRepository {
            override fun listAll(): List<Quest> = masters
        }

    private val clears = mutableMapOf<Pair<PlayerId, QuestId>, QuestClear>()

    private val questClearRepository =
        object : QuestClearRepository {
            override fun listByPlayerId(playerId: PlayerId): List<QuestClear> =
                clears.values.filter { it.playerId == playerId }

            override fun findByPlayerIdAndQuestId(
                playerId: PlayerId,
                questId: QuestId,
            ): QuestClear? = clears[playerId to questId]

            override fun save(questClear: QuestClear) {
                clears[questClear.playerId to questClear.questId] = questClear
            }
        }

    private val transaction =
        object : TransactionRunner {
            override fun <T> run(block: () -> T): T = block()
        }

    private var now = Instant.parse("2026-11-01T00:00:00Z")

    /** 呼ぶたびに `now` を返す（テストの中で時刻を進められるように） */
    private val clock =
        object : Clock() {
            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: java.time.ZoneId?): Clock = this

            override fun instant(): Instant = now
        }

    /** 偶数の Lv になったときのお札は 3 枚（settings.json の値ではなく、ここで決めた値が使われることを確かめる） */
    private val questConfigRepository =
        object : QuestConfigRepository {
            override fun load(): QuestConfig = QuestConfig(1.0, 0.2, 0, 3, fudaPerEvenLevel = 3)
        }

    private val service =
        questService(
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

    @Test
    fun `Lv1 ならメインクエストは 1 つめだけで、今日のお天気クエストも出る`() {
        val quests = service.listAvailableQuests(player)

        assertEquals(listOf("main-a", "weather-cloudy"), quests.map { it.quest.id.value })
    }

    @Test
    fun `メインクエストは Lv の数だけ、order の順に出る`() {
        level = 3

        val quests = service.listAvailableQuests(player)

        assertEquals(listOf("main-a", "main-b", "main-c", "weather-cloudy"), quests.map { it.quest.id.value })
    }

    @Test
    fun `お天気クエストは今日の天気のものだけ出る`() {
        todayWeatherId = WeatherId("sunny")

        val quests = service.listAvailableQuests(player)

        assertEquals(listOf("main-a", "weather-sunny"), quests.map { it.quest.id.value })
    }

    @Test
    fun `イベントクエストはまだ出さない（フェーズ 1_5）`() {
        level = 3

        val kinds = service.listAvailableQuests(player).map { it.quest.kind }

        assertTrue(QuestKind.Event !in kinds)
    }

    @Test
    fun `まだクリアしていなければ、どれもクリアしていない`() {
        val quests = service.listAvailableQuests(player)

        assertTrue(quests.none { it.isCleared })
    }

    @Test
    fun `クリアしたクエストは、一覧でクリア済みになり、Lv が上がって次のメインクエストが出る`() {
        service.clearQuest(player, QuestId("main-a"))

        val cleared = service.listAvailableQuests(player).associate { it.quest.id.value to it.isCleared }

        assertEquals(mapOf("main-a" to true, "main-b" to false, "weather-cloudy" to false), cleared)
    }

    @Test
    fun `初めてのクリアは 1 回目で、そのときの時刻を初クリアの日時にする`() {
        val cleared = service.clearQuest(player, QuestId("main-a")).clear

        assertEquals(1, cleared.count)
        assertEquals(Instant.parse("2026-11-01T00:00:00Z"), cleared.firstClearedAt)
    }

    @Test
    fun `2 回目のクリアは回数だけが増え、初クリアの日時は変わらない`() {
        service.clearQuest(player, QuestId("main-a"))
        now = Instant.parse("2026-11-02T00:00:00Z")

        val cleared = service.clearQuest(player, QuestId("main-a")).clear

        assertEquals(2, cleared.count)
        assertEquals(Instant.parse("2026-11-01T00:00:00Z"), cleared.firstClearedAt)
        assertEquals(listOf(2), questClearRepository.listByPlayerId(player).map { it.count })
    }

    @Test
    fun `ほかのプレイヤーのクリアは、自分の一覧に出ない`() {
        service.clearQuest(PlayerId(UUID.randomUUID()), QuestId("main-a"))

        assertTrue(service.listAvailableQuests(player).none { it.isCleared })
    }

    @Test
    fun `プレイヤーがいなければ例外（ログインしているのにいないのはバグ）`() {
        assertFailsWith<IllegalStateException> { service.listAvailableQuests(PlayerId(UUID.randomUUID())) }
    }

    @Test
    fun `メインクエストを初めてクリアすると Lv が上がり、偶数になったらお札をもらう`() {
        service.clearQuest(player, QuestId("main-a"))

        assertEquals(2, level)
        assertEquals(3, fuda)
    }

    @Test
    fun `上がった Lv が奇数なら、お札はもらえない`() {
        level = 2

        service.clearQuest(player, QuestId("main-b"))

        assertEquals(3, level)
        assertEquals(0, fuda)
    }

    @Test
    fun `同じメインクエストを 2 回目にクリアしても、Lv もお札も増えない`() {
        service.clearQuest(player, QuestId("main-a"))

        service.clearQuest(player, QuestId("main-a"))

        assertEquals(2, level)
        assertEquals(3, fuda)
    }

    @Test
    fun `お天気クエストやイベントクエストを初めてクリアしても、Lv は上がらない`() {
        service.clearQuest(player, QuestId("weather-cloudy"))
        service.clearQuest(player, QuestId("event-w"))

        assertEquals(1, level)
        assertEquals(0, fuda)
    }

    @Test
    fun `マスタにないクエストは例外で、何も記録しない（呼ぶ側のバグ）`() {
        assertFailsWith<IllegalStateException> { service.clearQuest(player, QuestId("nope")) }
        assertTrue(questClearRepository.listByPlayerId(player).isEmpty())
    }

    @Test
    fun `初めてクリアすると、そのクエストのキャラが仲間になる`() {
        service.clearQuest(player, QuestId("main-a"))

        assertEquals(listOf(CharacterId("a")), recruited)
    }

    @Test
    fun `2 回目のクリアは、当たりを引いたときだけ仲間になる`() {
        service.clearQuest(player, QuestId("main-a"))
        nextDouble = 0.2

        service.clearQuest(player, QuestId("main-a"))
        nextDouble = 0.1
        service.clearQuest(player, QuestId("main-a"))

        assertEquals(listOf(CharacterId("a"), CharacterId("a")), recruited)
    }

    @Test
    fun `お天気クエストをクリアすると、引いた個数だけアイテムをもらう`() {
        service.clearQuest(player, QuestId("weather-cloudy"))

        assertEquals(listOf(ItemId("moon-attack") to 2), dropped)
        assertTrue(recruited.isEmpty())
    }

    @Test
    fun `アイテムが 0 個に決まったら、アイテムをもらわない`() {
        nextInt = 0

        service.clearQuest(player, QuestId("weather-cloudy"))

        assertTrue(dropped.isEmpty())
    }

    @Test
    fun `報酬のないクエストをクリアしても、仲間もアイテムも増えない`() {
        service.clearQuest(player, QuestId("event-w"))

        assertTrue(recruited.isEmpty())
        assertTrue(dropped.isEmpty())
    }

    @Test
    fun `仲間になった初クリアの報酬には、上がったあとの Lv・お札・キャラが入る`() {
        val reward = service.clearQuest(player, QuestId("main-a")).reward

        assertEquals(
            GrantedReward(
                level = 2,
                isLevelUp = true,
                fudaGained = 3,
                recruitedCharacterId = CharacterId("a"),
                duplicate = null,
                drop = null,
                dropCount = 0,
            ),
            reward,
        )
    }

    @Test
    fun `被りの報酬には、上がったステータスが入り、仲間になったキャラは入らない`() {
        service.clearQuest(player, QuestId("main-a"))

        val reward = service.clearQuest(player, QuestId("main-a")).reward

        assertEquals(
            GrantedReward(
                level = 2,
                isLevelUp = false,
                fudaGained = 0,
                recruitedCharacterId = null,
                duplicate = GrantedReward.Duplicate(CharacterId("a"), Stat.DEFENCE),
                drop = null,
                dropCount = 0,
            ),
            reward,
        )
    }

    @Test
    fun `全部上限の被りなら、報酬の被りは null`() {
        duplicatedStat = null
        service.clearQuest(player, QuestId("main-a"))

        val reward = service.clearQuest(player, QuestId("main-a")).reward

        assertNull(reward.recruitedCharacterId)
        assertNull(reward.duplicate)
    }

    @Test
    fun `お天気クエストの報酬には、もらったアイテムと個数が入る`() {
        val reward = service.clearQuest(player, QuestId("weather-cloudy")).reward

        assertEquals(
            GrantedReward(
                level = 1,
                isLevelUp = false,
                fudaGained = 0,
                recruitedCharacterId = null,
                duplicate = null,
                drop = ItemId("moon-attack"),
                dropCount = 2,
            ),
            reward,
        )
    }

    private fun quest(
        id: String,
        order: Int,
        kind: QuestKind,
        rewards: QuestReward = QuestReward(recruit = null, drop = null),
    ): Quest =
        Quest(
            id = QuestId(id),
            name = id,
            order = order,
            kind = kind,
            stages = listOf(QuestStage("characters/$id/main", Attribute.YANG, listOf(EnemyAction.DEATHBLOW), 1)),
            rewards = rewards,
        )
}
