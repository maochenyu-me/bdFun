package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsIndex
import com.aritxonly.bdfun.core.model.settings.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class IndexedSettingsStateHolderTest {
    @Test fun backgroundAndPageExitPreferencesAreIndependent() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val repository = SettingsStateHolder.create(MemorySettingsPreferences(), TestHistoryCodec, scope)
            val settings = listOf("background_play", "show_disc_after_video").map {
                Setting(it, "switch", it, null, SettingValue.Flag(true))
            }
            val index = SettingsIndex(listOf(SettingsCategory("播放", "settings/player", null,
                listOf(SettingsGroup("后台", settings)))))
            val controller = IndexedSettingsStateHolder(index, repository, repository.state, scope)
            // 后台播放默认已改为关闭：先显式打开，验证两个开关互不写入。
            controller.update("background_play", SettingValue.Flag(true))
            controller.update("show_disc_after_video", SettingValue.Flag(false))
            assertTrue(repository.stopOnVideoPageExit)
            assertTrue(repository.backgroundPlay)
            controller.update("background_play", SettingValue.Flag(false))
            controller.update("show_disc_after_video", SettingValue.Flag(true))
            assertFalse(repository.stopOnVideoPageExit)
            assertFalse(repository.backgroundPlay)
        } finally { scope.cancel() }
    }

    @Test fun adaptiveBufferSwitchWritesThePlaybackRepository() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val prefs = MemorySettingsPreferences()
            val repository = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
            val setting = Setting("adaptive_buffering", "switch", "自适应缓冲", null, SettingValue.Flag(false))
            val index = SettingsIndex(listOf(SettingsCategory("播放", "settings/player", null,
                listOf(SettingsGroup("缓冲", listOf(setting))))))
            val controller = IndexedSettingsStateHolder(index, repository, repository.state, scope)
            assertEquals(SettingValue.Flag(false), controller.state.value.values["adaptive_buffering"])
            assertEquals(SettingUpdate.Updated, controller.update("adaptive_buffering", SettingValue.Flag(true)))
            assertTrue(repository.playback.adaptiveBuffering)
            assertEquals(true, prefs.values["adaptive_buffering"])
            assertEquals(SettingUpdate.Updated, controller.reset("adaptive_buffering"))
            assertFalse(repository.playback.adaptiveBuffering)
        } finally { scope.cancel() }
    }

    @Test fun preservesOldValuesAndWritesThroughOriginalController() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val prefs = MemorySettingsPreferences(mutableMapOf("background_play" to false))
            val original = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
            val setting = Setting("background_play", "boolean", "后台播放", null, SettingValue.Flag(true))
            val index = SettingsIndex(listOf(SettingsCategory("播放", "settings/playback", null,
                listOf(SettingsGroup("播放行为", listOf(setting))))))
            val controller = IndexedSettingsStateHolder(index, original, original.state, scope)
            assertEquals(SettingValue.Flag(false), controller.state.value.values["background_play"])
            assertEquals(SettingUpdate.Updated, controller.update("background_play", SettingValue.Flag(true)))
            assertTrue(original.backgroundPlay)
            assertEquals(true, prefs.values["background_play"])
            original.backgroundPlay = false
            assertEquals(SettingValue.Flag(false), controller.state.value.values["background_play"])
            controller.search("后台")
            assertEquals(1, controller.state.value.hits.size)
            assertEquals(SettingUpdate.Updated, controller.reset("background_play"))
            assertTrue(original.backgroundPlay)
        } finally { scope.cancel() }
    }

    @Test fun invalidValueOrUnknownKeyNeverWritesPreferences() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val prefs = MemorySettingsPreferences()
            val original = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
            val setting = Setting("quality", "select", "清晰度", null, SettingValue.Number(64),
                listOf(SettingOption("720P", SettingValue.Number(64)), SettingOption("1080P", SettingValue.Number(80))))
            val index = SettingsIndex(listOf(SettingsCategory("播放", "settings/playback", null,
                listOf(SettingsGroup("画质", listOf(setting))))))
            val controller = IndexedSettingsStateHolder(index, original, original.state, scope)
            val writes = prefs.applies
            assertTrue(controller.update("quality", SettingValue.Number(1)) is SettingUpdate.Rejected)
            assertTrue(controller.update("quality", SettingValue.Text("80")) is SettingUpdate.Rejected)
            assertTrue(controller.update("unknown", SettingValue.Flag(true)) is SettingUpdate.Rejected)
            assertEquals(writes, prefs.applies)
            controller.update("quality", SettingValue.Number(80))
            assertEquals(80, original.qualityPreference)
            assertEquals(80, prefs.values["quality"])
        } finally { scope.cancel() }
    }
}
