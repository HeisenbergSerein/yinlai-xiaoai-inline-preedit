// 维护唯一的外观设置状态源，并按版本串行写入持久化状态。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.concurrent.locks.ReentrantLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class UiDesign {
    MD,
    MIUIX,
}

data class UiSettings(
    val design: UiDesign = UiDesign.MD,
    val monet: Boolean = false,
)

val LocalUiDesign = staticCompositionLocalOf { UiSettings().design }

internal interface UiSettingsPreferences {
    fun readSettings(): UiSettings

    fun apply(settings: UiSettings): Boolean

    fun commit(settings: UiSettings): Boolean
}

internal class UiSettingsStateStore(
    private val preferences: UiSettingsPreferences,
    private val mutableState: MutableStateFlow<UiSettings>,
    initialSettings: UiSettings,
) {
    private data class Snapshot(
        val revision: Long,
        val settings: UiSettings,
    )

    private val stateLock = Any()
    private val persistenceLock = ReentrantLock(true)

    private var revision = 0L
    private var appliedRevision = 0L
    private var dirty = false

    init {
        mutableState.value = initialSettings
    }

    val state: StateFlow<UiSettings> = mutableState.asStateFlow()

    internal val isDirty: Boolean
        get() = synchronized(stateLock) { dirty }

    fun update(transform: (UiSettings) -> UiSettings) {
        val changed = synchronized(stateLock) {
            val current = mutableState.value
            val next = transform(current)
            if (next == current) {
                false
            } else {
                mutableState.value = next
                revision += 1
                dirty = true
                true
            }
        }

        if (changed) {
            applyLatest()
        }
    }

    fun persistNow(): Boolean {
        persistenceLock.lock()
        return try {
            val snapshot = synchronized(stateLock) {
                if (!dirty) {
                    return true
                }
                Snapshot(revision, mutableState.value)
            }

            val committed = try {
                preferences.commit(snapshot.settings)
            } catch (_: Exception) {
                false
            }

            if (committed) {
                synchronized(stateLock) {
                    appliedRevision = maxOf(appliedRevision, snapshot.revision)
                    dirty = revision > snapshot.revision
                }
            }
            committed
        } finally {
            persistenceLock.unlock()
        }
    }

    private fun applyLatest() {
        persistenceLock.lock()
        try {
            val snapshot = synchronized(stateLock) {
                if (revision <= appliedRevision) {
                    null
                } else {
                    Snapshot(revision, mutableState.value)
                }
            } ?: return

            val applied = try {
                preferences.apply(snapshot.settings)
            } catch (_: Exception) {
                false
            }

            if (applied) {
                synchronized(stateLock) {
                    appliedRevision = maxOf(appliedRevision, snapshot.revision)
                }
            }
        } finally {
            persistenceLock.unlock()
        }
    }
}

internal fun createUiSettingsStateStore(
    preferences: UiSettingsPreferences,
    mutableState: MutableStateFlow<UiSettings> = MutableStateFlow(UiSettings()),
): UiSettingsStateStore =
    UiSettingsStateStore(
        preferences = preferences,
        mutableState = mutableState,
        initialSettings = preferences.readSettings(),
    )

object UiSettingsStore {
    private const val PREFERENCES_NAME = "yinlai_ui_settings"
    private const val KEY_DESIGN = "design"
    private const val KEY_MONET = "monet"
    private const val KEY_MD_DEFAULT_MIGRATED = "md_default_migrated_v15"

    private val stateLock = Any()
    private val mutableState = MutableStateFlow(UiSettings())

    val state: StateFlow<UiSettings> = mutableState.asStateFlow()

    private var stateStore: UiSettingsStateStore? = null

    fun initialize(context: Context) {
        synchronized(stateLock) {
            prepareLocked(context)
        }
    }

    fun update(
        context: Context,
        transform: (UiSettings) -> UiSettings,
    ) {
        val store = synchronized(stateLock) {
            prepareLocked(context)
        }
        store?.update(transform)
    }

    fun persistNow(): Boolean {
        val store = synchronized(stateLock) { stateStore } ?: return false
        return store.persistNow()
    }

    private fun prepareLocked(context: Context): UiSettingsStateStore? {
        stateStore?.let { return it }

        return try {
            val applicationContext = try {
                context.applicationContext ?: context
            } catch (_: Exception) {
                context
            }
            val sharedPreferences = applicationContext.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE,
            )
            createUiSettingsStateStore(
                preferences = SharedPreferencesUiSettingsPreferences(sharedPreferences),
                mutableState = mutableState,
            ).also { stateStore = it }
        } catch (_: Exception) {
            null
        }
    }

    private class SharedPreferencesUiSettingsPreferences(
        private val preferences: SharedPreferences,
    ) : UiSettingsPreferences {
        override fun readSettings(): UiSettings {
            val defaults = UiSettings()
            // 1.0.15 一次性迁移：旧版已存的 Miuix 选择不再盖住新默认，升级后直接 MD + 固定雾海蓝。
            // 迁移后用户再手动切回 Miuix / 打开莫奈，都会按其选择保留，不会反复覆盖。
            val migrated = try {
                preferences.getBoolean(KEY_MD_DEFAULT_MIGRATED, false)
            } catch (_: Exception) {
                false
            }
            if (!migrated) {
                try {
                    preferences.edit()
                        .putString(KEY_DESIGN, defaults.design.name)
                        .putBoolean(KEY_MONET, defaults.monet)
                        .putBoolean(KEY_MD_DEFAULT_MIGRATED, true)
                        .apply()
                } catch (_: Exception) {
                    // 写入失败不阻断启动；本次仍按新默认显示，下次启动重试迁移。
                }
                return defaults
            }
            val design = try {
                UiDesign.valueOf(
                    preferences.getString(KEY_DESIGN, defaults.design.name)
                        ?: defaults.design.name,
                )
            } catch (_: Exception) {
                defaults.design
            }

            val monet = try {
                preferences.getBoolean(KEY_MONET, defaults.monet)
            } catch (_: Exception) {
                defaults.monet
            }

            return UiSettings(
                design = design,
                monet = monet,
            )
        }

        override fun apply(settings: UiSettings): Boolean =
            try {
                val editor = preferences.edit()
                writeSettings(editor, settings)
                editor.apply()
                true
            } catch (_: Exception) {
                false
            }

        override fun commit(settings: UiSettings): Boolean =
            try {
                val editor = preferences.edit()
                writeSettings(editor, settings)
                editor.commit()
            } catch (_: Exception) {
                false
            }

        private fun writeSettings(
            editor: SharedPreferences.Editor,
            settings: UiSettings,
        ) {
            editor.putString(KEY_DESIGN, settings.design.name)
            editor.putBoolean(KEY_MONET, settings.monet)
            editor.putBoolean(KEY_MD_DEFAULT_MIGRATED, true)
        }
    }
}
