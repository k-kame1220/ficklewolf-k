package com.ficklewolf.k.character.api

import com.ficklewolf.k.shared.kernel.Stat

sealed interface AcquireCharacterResult {
    data object Recruited : AcquireCharacterResult

    data class Duplicated(
        val stat: Stat?,
    ) : AcquireCharacterResult
}
