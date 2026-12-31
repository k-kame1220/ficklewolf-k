package com.ficklewolf.k.quest.domain

import com.ficklewolf.k.shared.kernel.ItemId
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ItemDropTest {
    @Test
    fun `0 個以下の ItemDrop は作れない`() {
        assertFailsWith<IllegalArgumentException> { ItemDrop(ItemId("moon-attack"), 0) }
        assertFailsWith<IllegalArgumentException> { ItemDrop(ItemId("moon-attack"), -1) }
    }
}
