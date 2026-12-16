package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.model.PlayerProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "yusuf_saliha_progress")

class ProgressRepository(private val context: Context) {

    private object Keys {
        val SELECTED_HERO = stringPreferencesKey("selected_hero")
        val SELECTED_COSTUME = stringPreferencesKey("selected_costume")
        val BEST_SCORE = intPreferencesKey("best_score")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val YUSUF_FACE_VER = intPreferencesKey("yusuf_face_ver")
        val SALIHA_FACE_VER = intPreferencesKey("saliha_face_ver")
        val UPDATE_REPO_SLUG = stringPreferencesKey("update_repo_slug")
    }

    val progressFlow: Flow<PlayerProgress> = context.gameDataStore.data.map { prefs ->
        val savedRepo = prefs[Keys.UPDATE_REPO_SLUG].orEmpty().ifBlank { BuildConfig.UPDATE_REPO_SLUG }
        PlayerProgress(
            selectedHero = HeroAvatar.fromId(prefs[Keys.SELECTED_HERO]),
            selectedCostume = HeroCostume.fromId(prefs[Keys.SELECTED_COSTUME]),
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            totalCoins = prefs[Keys.TOTAL_COINS] ?: 0,
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 3),
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            yusufCustomFaceVersion = prefs[Keys.YUSUF_FACE_VER] ?: 0,
            salihaCustomFaceVersion = prefs[Keys.SALIHA_FACE_VER] ?: 0,
            updateRepoSlug = savedRepo
        )
    }

    suspend fun setSelectedHero(hero: HeroAvatar) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SELECTED_HERO] = hero.id
        }
    }

    suspend fun setSelectedCostume(costume: HeroCostume) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SELECTED_COSTUME] = costume.id
        }
    }

    suspend fun bumpCustomFaceVersion(hero: HeroAvatar, clear: Boolean = false) {
        context.gameDataStore.edit { prefs ->
            val key = if (hero == HeroAvatar.YUSUF) Keys.YUSUF_FACE_VER else Keys.SALIHA_FACE_VER
            prefs[key] = if (clear) 0 else ((prefs[key] ?: 0) + 1).coerceAtLeast(1)
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.IS_MUTED] = muted
        }
    }

    suspend fun setUpdateRepoSlug(slug: String) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.UPDATE_REPO_SLUG] = slug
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
