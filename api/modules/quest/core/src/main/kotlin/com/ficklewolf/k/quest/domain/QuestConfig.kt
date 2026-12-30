package com.ficklewolf.k.quest.domain

data class QuestConfig(
    val firstClearRecruitRate: Double,
    val repeatRecruitRate: Double,
    val weatherItemDropMin: Int,
    val weatherItemDropMax: Int,
    val fudaPerEvenLevel: Int,
) {
    fun fudaForLevel(level: Int): Int = if (level % 2 == 0) fudaPerEvenLevel else 0
}
