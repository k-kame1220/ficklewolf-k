package com.ficklewolf.k.character.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.Stat
import com.ficklewolf.k.shared.kernel.Stats
import java.util.UUID
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CharacterInventoryTest {
    private val a = CharacterId("a")
    private val max = Stats(hp = 2, attack = 2, defence = 2)
    private val empty = CharacterInventory.empty(PlayerId(UUID.randomUUID()))

    @Test
    fun `持っていないキャラなら仲間になり、被りは 0 から始まる`() {
        val random = PickRandom(index = 0)

        val acquisition = empty.acquire(a, max, random)

        assertEquals(CharacterAcquisition.Recruited(owning(CharacterInvestment.ZERO)), acquisition)
        assertNull(random.candidateCount)
    }

    @Test
    fun `被りなら、選ばれたステータスだけが 1 上がる。使ったアイテムの数は変わらない`() {
        val itemUses = Stats(3, 4, 5)

        val acquisition =
            owning(CharacterInvestment(Stats(1, 0, 0), itemUses)).acquire(a, max, PickRandom(index = 1))

        assertEquals(
            CharacterAcquisition.Duplicated(owning(CharacterInvestment(Stats(1, 1, 0), itemUses)), Stat.ATTACK),
            acquisition,
        )
    }

    @Test
    fun `上限に達したステータスは候補に入らない`() {
        val random = PickRandom(index = 0)

        val acquisition = owning(CharacterInvestment(Stats(2, 1, 0), Stats.ZERO)).acquire(a, max, random)

        assertEquals(2, random.candidateCount)
        assertEquals(
            CharacterAcquisition.Duplicated(owning(CharacterInvestment(Stats(2, 2, 0), Stats.ZERO)), Stat.ATTACK),
            acquisition,
        )
    }

    @Test
    fun `全部上限なら何も変わらず、上がったステータスは null`() {
        val full = owning(CharacterInvestment(max, Stats.ZERO))

        assertEquals(CharacterAcquisition.Duplicated(full, null), full.acquire(a, max, PickRandom(index = 0)))
    }

    private fun owning(investment: CharacterInvestment): CharacterInventory =
        empty.copy(investments = mapOf(a to investment))

    /** 候補の `index` 番目を選ぶ乱数。候補の数を覚えておく */
    private class PickRandom(
        private val index: Int,
    ) : Random() {
        var candidateCount: Int? = null
            private set

        override fun nextBits(bitCount: Int): Int = error("使わない")

        override fun nextInt(until: Int): Int {
            candidateCount = until
            return index
        }
    }
}
