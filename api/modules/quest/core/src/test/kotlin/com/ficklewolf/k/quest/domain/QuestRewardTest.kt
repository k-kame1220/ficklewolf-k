package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.ItemId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuestRewardTest {
    /** 初クリアは必ず仲間、2 回目からは 20%。アイテムは 0〜3 個 */
    private val config = QuestConfig(1.0, 0.2, 0, 3, fudaPerEvenLevel = 1)

    private val mainReward = QuestReward(recruit = CharacterId("a"), drop = null)
    private val weatherReward = QuestReward(recruit = null, drop = ItemId("moon-attack"))

    @Test
    fun `初クリアなら、乱数がいちばん大きくても仲間になる`() {
        val drawn = mainReward.draw(isFirstClear = true, config, FixedRandom(double = 0.999))

        assertEquals(CharacterId("a"), drawn.recruit)
    }

    @Test
    fun `2 回目からは、乱数が 0_2 より小さいときだけ仲間になる`() {
        val hit = mainReward.draw(isFirstClear = false, config, FixedRandom(double = 0.199))
        val miss = mainReward.draw(isFirstClear = false, config, FixedRandom(double = 0.2))

        assertEquals(CharacterId("a"), hit.recruit)
        assertNull(miss.recruit)
    }

    @Test
    fun `仲間になるキャラがいないクエストは、仲間にならない`() {
        val drawn = weatherReward.draw(isFirstClear = true, config, FixedRandom(double = 0.0))

        assertNull(drawn.recruit)
    }

    @Test
    fun `アイテムの個数は settings の下限から上限まで（上限を含む）で引く`() {
        val random = FixedRandom(int = 3)

        val drawn = weatherReward.draw(isFirstClear = false, config, random)

        assertEquals(0 to 4, random.intRange)
        assertEquals(ItemId("moon-attack"), drawn.drop)
        assertEquals(3, drawn.dropCount)
    }

    @Test
    fun `アイテムが 0 個に決まったら、落ちるアイテムもない`() {
        val drawn = weatherReward.draw(isFirstClear = false, config, FixedRandom(int = 0))

        assertNull(drawn.drop)
        assertEquals(0, drawn.dropCount)
    }

    @Test
    fun `落ちるアイテムがないクエストは、個数を引かずに 0 個`() {
        val random = FixedRandom()

        val drawn = mainReward.draw(isFirstClear = true, config, random)

        assertNull(drawn.drop)
        assertEquals(0, drawn.dropCount)
        assertNull(random.intRange)
    }

    /** 決まった値を返す乱数。`nextInt(from, until)` に渡された範囲を覚えておく */
    private class FixedRandom(
        private val double: Double = 0.0,
        private val int: Int = 0,
    ) : Random() {
        var intRange: Pair<Int, Int>? = null
            private set

        override fun nextBits(bitCount: Int): Int = error("使わない")

        override fun nextDouble(): Double = double

        override fun nextInt(
            from: Int,
            until: Int,
        ): Int {
            intRange = from to until
            return int
        }
    }
}
