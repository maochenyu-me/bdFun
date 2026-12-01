// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.storage

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

class SponsorSubmissionIdentityStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("sponsor_submission", Context.MODE_PRIVATE)

    @Synchronized
    fun userId(): String {
        preferences.getString(KEY, null)?.takeIf(String::isNotBlank)?.let { return it }
        val bytes = ByteArray(16).also(SecureRandom()::nextBytes)
        val generated = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
        preferences.edit().putString(KEY, generated).apply()
        return generated
    }

    @Synchronized
    fun reset(): String {
        preferences.edit().remove(KEY).apply()
        return userId()
    }

    private companion object { const val KEY = "user_id" }
}
