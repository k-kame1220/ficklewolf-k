package com.ficklewolf.k.character.application

import com.ficklewolf.k.character.api.AcquireCharacterResult
import com.ficklewolf.k.character.api.CharacterApi
import com.ficklewolf.k.character.domain.CharacterAcquisition
import com.ficklewolf.k.shared.kernel.CharacterId
import com.ficklewolf.k.shared.kernel.PlayerId

fun characterApi(characterService: CharacterService): CharacterApi = DefaultCharacterApi(characterService)

internal class DefaultCharacterApi(
    private val characterService: CharacterService,
) : CharacterApi {
    override fun owns(
        playerId: PlayerId,
        characterId: CharacterId,
    ): Boolean = characterService.ownsCharacter(playerId, characterId)

    override fun acquire(
        playerId: PlayerId,
        characterId: CharacterId,
    ): AcquireCharacterResult =
        when (val result = characterService.acquireCharacter(playerId, characterId)) {
            is CharacterAcquisition.Recruited -> {
                AcquireCharacterResult.Recruited
            }

            is CharacterAcquisition.Duplicated -> {
                AcquireCharacterResult.Duplicated(result.stat)
            }
        }

    override fun getStarterId(): CharacterId = characterService.getStarterCharacter().id
}
