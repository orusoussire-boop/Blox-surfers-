package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = SINGLE_PLAYER_ID,
    val coins: Int = INITIAL_COINS,
    val highScore: Int = 0,
    val totalRuns: Int = 0,
    val totalCoinsCollected: Int = 0
) {
    companion object {
        const val SINGLE_PLAYER_ID = 1
        const val INITIAL_COINS = 50
    }
}
