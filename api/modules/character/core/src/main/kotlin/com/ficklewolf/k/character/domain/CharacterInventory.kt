package com.ficklewolf.k.character.domain

import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.Stat
import com.ficklewolf.k.shared.kernel.Stats
import kotlin.random.Random

data class CharacterInventory(
    val playerId: PlayerId,
    val investments: Map<CharacterId, CharacterInvestment>,
) {
    operator fun get(characterId: CharacterId): CharacterInvestment =
        investments[characterId] ?: CharacterInvestment.ZERO

    fun owns(characterId: CharacterId): Boolean = characterId in investments

    fun acquire(
        characterId: CharacterId,
        duplicateBonusMax: Stats,
        random: Random,
    ): CharacterAcquisition {
        if (!owns(characterId)) {
            return CharacterAcquisition
                .Recruited(copy(investments = investments + (characterId to CharacterInvestment.ZERO)))
        }

        val current = this[characterId]
        val candidates = Stat.entries.filter { current.duplicates[it] < duplicateBonusMax[it] }
        if (candidates.isEmpty()) return CharacterAcquisition.Duplicated(this, null)

        val stat = candidates.random(random)
        val duplicates = current.duplicates.plus(stat, 1)
        return CharacterAcquisition
            .Duplicated(
                copy(investments = investments + (characterId to current.copy(duplicates = duplicates))),
                stat,
            )
    }

    fun enhance(
        characterId: CharacterId,
        items: Stats,
        itemUseMax: Stats,
    ): CharacterInventory? {
        val current = this[characterId]
        val itemUses = current.itemUses + items
        if (Stat.entries.any { itemUses[it] > itemUseMax[it] }) return null
        return copy(investments = investments + (characterId to current.copy(itemUses = itemUses)))
    }

    companion object {
        fun empty(playerId: PlayerId): CharacterInventory = CharacterInventory(playerId, emptyMap())
    }
}
