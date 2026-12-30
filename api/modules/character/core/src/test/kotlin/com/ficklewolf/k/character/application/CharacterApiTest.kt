package com.ficklewolf.k.character.application

import com.ficklewolf.k.character.api.AcquireCharacterResult
import com.ficklewolf.k.character.domain.Character
import com.ficklewolf.k.character.domain.CharacterAcquisition
import com.ficklewolf.k.character.domain.CharacterAssets
import com.ficklewolf.k.character.domain.CharacterInventory
import com.ficklewolf.k.character.domain.OwnedCharacter
import com.ficklewolf.k.shared.kernel.Attribute
import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.PlayerId
import com.ficklewolf.k.shared.kernel.Stat
import com.ficklewolf.k.shared.kernel.Stats
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CharacterApiTest {
    private val zero =
        Character(
            no = 1,
            id = CharacterId("zero"),
            name = "ZERO",
            attribute = Attribute.MOON,
            description = "説明",
            assets = CharacterAssets("characters/zero/main", "characters/zero/icon", "characters/zero/home"),
            baseStats = Stats.ZERO,
            duplicateBonusMax = Stats.ZERO,
        )

    /** 被りで上がるステータス（全部上限なら null） */
    private var duplicatedStat: Stat? = Stat.ATTACK

    private val owned = mutableSetOf<Pair<PlayerId, CharacterId>>()

    private val characterService =
        object : CharacterService {
            override fun findCharacter(id: CharacterId): Character? = if (id == zero.id) zero else null

            override fun listOwnedCharacters(playerId: PlayerId): List<OwnedCharacter> = error("使わない")

            override fun ownsCharacter(
                playerId: PlayerId,
                characterId: CharacterId,
            ): Boolean = (playerId to characterId) in owned

            override fun acquireCharacter(
                playerId: PlayerId,
                characterId: CharacterId,
            ): CharacterAcquisition {
                val inventory = CharacterInventory.empty(playerId)
                return if (owned.add(playerId to characterId)) {
                    CharacterAcquisition.Recruited(inventory)
                } else {
                    CharacterAcquisition.Duplicated(inventory, duplicatedStat)
                }
            }

            override fun enhanceCharacter(
                playerId: PlayerId,
                characterId: CharacterId,
                items: Stats,
            ): EnhanceCharacterResult = error("使わない")

            override fun getStarterCharacter(): Character = zero
        }

    private val api = characterApi(characterService)

    private val player = PlayerId(UUID.randomUUID())

    @Test
    fun `初めて手に入れたら Recruited`() {
        assertEquals(AcquireCharacterResult.Recruited, api.acquire(player, zero.id))
        assertTrue(api.owns(player, zero.id))
    }

    @Test
    fun `被りなら、上がったステータスも返す`() {
        api.acquire(player, zero.id)

        assertEquals(AcquireCharacterResult.Duplicated(Stat.ATTACK), api.acquire(player, zero.id))
    }

    @Test
    fun `全部上限の被りなら、上がったステータスは null`() {
        duplicatedStat = null
        api.acquire(player, zero.id)

        assertEquals(AcquireCharacterResult.Duplicated(null), api.acquire(player, zero.id))
    }

    @Test
    fun `手に入れていないキャラは持っていない`() {
        assertFalse(api.owns(player, zero.id))
    }

    @Test
    fun `最初のキャラは ID だけを返す`() {
        assertEquals(CharacterId("zero"), api.getStarterId())
    }
}
