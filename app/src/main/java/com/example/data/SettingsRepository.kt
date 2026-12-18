package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.BotDifficulty
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.HudControlId
import com.example.game.model.HudControlPlacement
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.strikeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "strike_classic_prefs"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LOOK_SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val AUTO_FIRE = booleanPreferencesKey("auto_fire")
        val AIM_ASSIST = booleanPreferencesKey("aim_assist")
        val AUTO_AIM_LOCK = booleanPreferencesKey("auto_aim_lock")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")

        val LAST_MAP = stringPreferencesKey("last_map")
        val LAST_MODE = stringPreferencesKey("last_mode")
        val LAST_TEAM = stringPreferencesKey("last_team")
        val LAST_T_BOTS = intPreferencesKey("last_t_bots")
        val LAST_CT_BOTS = intPreferencesKey("last_ct_bots")
        val LAST_DIFFICULTY = stringPreferencesKey("last_difficulty")

        fun ctrlX(id: HudControlId) = floatPreferencesKey("ctrl_x_${id.name}")
        fun ctrlY(id: HudControlId) = floatPreferencesKey("ctrl_y_${id.name}")
        fun ctrlScale(id: HudControlId) = floatPreferencesKey("ctrl_s_${id.name}")
        fun ctrlOpacity(id: HudControlId) = floatPreferencesKey("ctrl_a_${id.name}")
        fun ctrlVisible(id: HudControlId) = booleanPreferencesKey("ctrl_v_${id.name}")
    }

    val touchHudConfigFlow: Flow<TouchHudConfig> = context.strikeDataStore.data.map { prefs ->
        val placements = HudControlId.entries.associateWith { id ->
            HudControlPlacement(
                id = id,
                xFraction = prefs[Keys.ctrlX(id)] ?: id.defaultX,
                yFraction = prefs[Keys.ctrlY(id)] ?: id.defaultY,
                scale = prefs[Keys.ctrlScale(id)] ?: id.defaultScale,
                opacity = prefs[Keys.ctrlOpacity(id)] ?: id.defaultOpacity,
                visible = prefs[Keys.ctrlVisible(id)] ?: true
            )
        }
        TouchHudConfig(
            placements = placements,
            lookSensitivity = prefs[Keys.LOOK_SENSITIVITY] ?: 1.0f,
            autoFire = prefs[Keys.AUTO_FIRE] ?: false,
            aimAssist = prefs[Keys.AIM_ASSIST] ?: true,
            autoAimLock = prefs[Keys.AUTO_AIM_LOCK] ?: true,
            invertY = prefs[Keys.INVERT_Y] ?: false,
            showFps = prefs[Keys.SHOW_FPS] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
            leftHandedMode = prefs[Keys.LEFT_HANDED] ?: false
        )
    }

    val matchSetupFlow: Flow<MatchSetupConfig> = context.strikeDataStore.data.map { prefs ->
        val map = runCatching {
            GameMap.valueOf(prefs[Keys.LAST_MAP] ?: GameMap.CS_ITALY.name)
        }.getOrDefault(GameMap.CS_ITALY)

        val mode = runCatching {
            GameMode.valueOf(prefs[Keys.LAST_MODE] ?: map.defaultMode.name)
        }.getOrDefault(map.defaultMode)

        val team = runCatching {
            Team.valueOf(prefs[Keys.LAST_TEAM] ?: Team.COUNTER_TERRORIST.name)
        }.getOrDefault(Team.COUNTER_TERRORIST)

        val diff = runCatching {
            BotDifficulty.valueOf(prefs[Keys.LAST_DIFFICULTY] ?: BotDifficulty.NORMAL.name)
        }.getOrDefault(BotDifficulty.NORMAL)

        MatchSetupConfig(
            map = map,
            mode = mode,
            playerTeam = team,
            terroristBots = prefs[Keys.LAST_T_BOTS] ?: 5,
            ctBots = prefs[Keys.LAST_CT_BOTS] ?: 4,
            difficulty = diff
        )
    }

    suspend fun saveTouchHudConfig(config: TouchHudConfig) {
        context.strikeDataStore.edit { prefs ->
            prefs[Keys.LOOK_SENSITIVITY] = config.lookSensitivity
            prefs[Keys.AUTO_FIRE] = config.autoFire
            prefs[Keys.AIM_ASSIST] = config.aimAssist
            prefs[Keys.AUTO_AIM_LOCK] = config.autoAimLock
            prefs[Keys.INVERT_Y] = config.invertY
            prefs[Keys.SHOW_FPS] = config.showFps
            prefs[Keys.SOUND_ENABLED] = config.soundEnabled
            prefs[Keys.MASTER_VOLUME] = config.masterVolume
            prefs[Keys.LEFT_HANDED] = config.leftHandedMode

            config.placements.forEach { (id, p) ->
                prefs[Keys.ctrlX(id)] = p.xFraction
                prefs[Keys.ctrlY(id)] = p.yFraction
                prefs[Keys.ctrlScale(id)] = p.scale
                prefs[Keys.ctrlOpacity(id)] = p.opacity
                prefs[Keys.ctrlVisible(id)] = p.visible
            }
        }
    }

    suspend fun saveMatchSetup(setup: MatchSetupConfig) {
        context.strikeDataStore.edit { prefs ->
            prefs[Keys.LAST_MAP] = setup.map.name
            prefs[Keys.LAST_MODE] = setup.mode.name
            prefs[Keys.LAST_TEAM] = setup.playerTeam.name
            prefs[Keys.LAST_T_BOTS] = setup.terroristBots
            prefs[Keys.LAST_CT_BOTS] = setup.ctBots
            prefs[Keys.LAST_DIFFICULTY] = setup.difficulty.name
        }
    }

    suspend fun resetTouchHudConfig() {
        saveTouchHudConfig(TouchHudConfig())
    }
}
