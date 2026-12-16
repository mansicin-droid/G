package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.HeroAvatar
import com.example.model.PlayerProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "yusuf_saliha_progress")

class ProgressRepository(private val context: Context) {

    private object Keys {
        val SELECTED_HERO = stringPreferencesKey("selected_hero")
        val BEST_SCORE = intPreferencesKey("best_score")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val IS_MUTED = booleanPreferencesKey("is_muted")
    }

    val progressFlow: Flow<PlayerProgress> = context.gameDataStore.data.map { prefs ->
        PlayerProgress(
            selectedHero = HeroAvatar.fromId(prefs[Keys.SELECTED_HERO]),
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            totalCoins = prefs[Keys.TOTAL_COINS] ?: 0,
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 3),
            isMuted = prefs[Keys.IS_MUTED] ?: false
        )
    }

    suspend fun setSelectedHero(hero: HeroAvatar) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SELECTED_HERO] = hero.id
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.IS_MUTED] = muted
        }
    }

    suspend fun recordLevelResult(score: Int, coinsEarned: Int, unlockedNextLevel: Int) {
        context.gameDataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_SCORE] ?: 0
            if (score > currentBest) {
                prefs[Keys.BEST_SCORE] = score
            }
            val currentCoins = prefs[Keys.TOTAL_COINS] ?: 0
            prefs[Keys.TOTAL_COINS] = currentCoins + coinsEarned
            val currentHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (unlockedNextLevel > currentHighest) {
                prefs[Keys.HIGHEST_LEVEL] = unlockedNextLevel.coerceIn(1, 3)
            }
        }
    }
}
