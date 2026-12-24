package com.aritxonly.bdfun.infra.storage

import com.aritxonly.bdfun.core.domain.SettingsBackupCodec
import com.aritxonly.bdfun.core.domain.SettingsBackupImport
import com.aritxonly.bdfun.core.domain.SettingsBackupMeta
import com.aritxonly.bdfun.core.domain.SettingsIndex
import com.aritxonly.bdfun.core.model.settings.SettingValue
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 设置页选项备份：JSON 文档 + 当前索引校验；未知设置键忽略，出错整份拒绝。 */
class JsonSettingsBackupCodec : SettingsBackupCodec {
    override fun encode(values: Map<String, SettingValue>, meta: SettingsBackupMeta): String {
        val settings = JSONObject()
        values.toSortedMap().forEach { (key, value) -> settings.put(key, encodeValue(value)) }
        return JSONObject().apply {
            put("format", FORMAT)
            put("app", APP_ID)
            put("version_name", meta.versionName)
            put("version_code", meta.versionCode)
            put("exported_at", meta.exportedAt)
            put("settings", settings)
        }.toString(2)
    }

    override fun decode(json: String, index: SettingsIndex): SettingsBackupImport = try {
        require(json.length <= MAX_CHARS) { "备份文件过大" }
        val root = JSONObject(json)
        require(root.optInt("format", -1) == FORMAT) { "不是可识别的 bdFun 设置备份文件" }
        val settings = root.optJSONObject("settings") ?: throw IllegalArgumentException("缺少设置内容")
        val values = LinkedHashMap<String, SettingValue>()
        var ignored = 0
        val keys = settings.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val setting = index.settings[key]
            if (setting == null || setting.storage != "settings") {
                ignored++
                continue
            }
            val value = decodeValue(settings.get(key), setting.default)
                ?: return SettingsBackupImport.Invalid("设置项「$key」的值类型不匹配")
            if (!index.accepts(setting, value)) {
                return SettingsBackupImport.Invalid("设置项「$key」的值不在可选范围内")
            }
            values[key] = value
        }
        SettingsBackupImport.Success(values, ignored)
    } catch (error: JSONException) {
        SettingsBackupImport.Invalid("文件不是有效的 JSON")
    } catch (error: IllegalArgumentException) {
        SettingsBackupImport.Invalid(error.message ?: "备份文件不合法")
    }

    private fun encodeValue(value: SettingValue): Any = when (value) {
        is SettingValue.Flag -> value.value
        is SettingValue.Number -> value.value
        // 用字符串再转 Double，避免 1.1f 写成 1.100000023841858。
        is SettingValue.Decimal -> value.value.toString().toDouble()
        is SettingValue.Text -> value.value
        is SettingValue.TextSet -> JSONArray(value.value.sorted())
    }

    private fun decodeValue(raw: Any, default: SettingValue): SettingValue? = when (default) {
        is SettingValue.Flag -> (raw as? Boolean)?.let(SettingValue::Flag)
        is SettingValue.Number -> (raw as? Int)?.let(SettingValue::Number)
        is SettingValue.Decimal -> (raw as? Number)?.toFloat()?.takeIf { it.isFinite() }?.let(SettingValue::Decimal)
        is SettingValue.Text -> (raw as? String)?.let(SettingValue::Text)
        is SettingValue.TextSet -> {
            val array = raw as? JSONArray ?: return null
            val items = mutableListOf<String>()
            for (i in 0 until array.length()) {
                items += array.opt(i) as? String ?: return null
            }
            SettingValue.TextSet(items.toSet())
        }
    }

    private companion object {
        const val FORMAT = 1
        const val APP_ID = "com.aritxonly.bdfun"
        const val MAX_CHARS = 1_048_576
    }
}
