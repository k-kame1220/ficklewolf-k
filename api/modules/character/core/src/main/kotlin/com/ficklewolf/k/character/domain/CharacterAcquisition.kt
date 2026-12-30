package com.ficklewolf.k.character.domain

import com.ficklewolf.k.shared.kernel.Stat

sealed interface CharacterAcquisition {
    val inventory: CharacterInventory

    data class Recruited(
        override val inventory: CharacterInventory,
    ) : CharacterAcquisition

    data class Duplicated(
        override val inventory: CharacterInventory,
        val stat: Stat?,
    ) : CharacterAcquisition
}
