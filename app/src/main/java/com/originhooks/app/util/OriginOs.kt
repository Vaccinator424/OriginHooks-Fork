package com.originhooks.app.util

import android.os.Build

object OriginOs {
    enum class Version { OS5, OS6, OS7, UNKNOWN }

    @Volatile
    private var cached: Version? = null

    fun get(): Version {
        cached?.let { return it }
        val detected = detect()
        cached = detected
        return detected
    }

    private fun detect(): Version {
        // 1) Android SDK is the most reliable OS generation marker on vivo:
        //    Android 15 = OriginOS 5, Android 16 = OriginOS 6, Android 17 = OriginOS 7.
        when (Build.VERSION.SDK_INT) {
            35 -> return Version.OS5
            36 -> return Version.OS6
            37 -> return Version.OS7
        }
        // 2) Fallback: parse vivo version properties. Values look like
        //    "PD2425_A_15.0.19.2.W10.V000L1", "OriginOS 6", "OS 6.0" or "6.0".
        //    vivo encodes the Android/OriginOS generation after an underscore or
        //    as the first dotted component, so ignore model digits before it.
        val prop = firstProp(
            "ro.vivo.os.version",
            "ro.originos.version",
            "ro.vivo.product.version",
            "ro.vivo.rom.version",
            "ro.build.version.bbk",
        ).orEmpty()
        val branding = Regex("""(?i)(?:origin\s*os|originos|\bOS)\s*[:_-]?\s*(\d+)""").find(prop)
        val afterUnderscore = Regex("""_(\d+)(?:\.|$)""").find(prop)
        val dotted = Regex("""(?:^|[^0-9])(\d+)\.\d+""").find(prop)
        val major = (branding ?: afterUnderscore ?: dotted)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
        when (major) {
            5, 15 -> return Version.OS5
            6, 16 -> return Version.OS6
            7, 17 -> return Version.OS7
        }
        // 3) Last resort: Android release string ("15", "16", "17").
        val releaseMajor = Build.VERSION.RELEASE.substringBefore('.').toIntOrNull()
        return when {
            releaseMajor != null && releaseMajor >= 17 -> Version.OS7
            releaseMajor == 16 -> Version.OS6
            releaseMajor == 15 -> Version.OS5
            Build.VERSION.SDK_INT >= 37 -> Version.OS7
            Build.VERSION.SDK_INT == 36 -> Version.OS6
            Build.VERSION.SDK_INT == 35 -> Version.OS5
            else -> Version.UNKNOWN
        }
    }

    private fun firstProp(vararg keys: String): String? {
        for (key in keys) {
            val value = readProp(key)
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun readProp(key: String): String? {
        return runCatching {
            val cls = Class.forName("android.os.SystemProperties")
            val m = cls.getMethod("get", String::class.java, String::class.java)
            (m.invoke(null, key, "") as? String)?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
    /** OS6/OS7 use the untouched upstream v3.6.0 implementations. */
    fun useUpstreamCode(): Boolean = when (get()) {
        Version.OS6, Version.OS7 -> true
        else -> false
    }

    /** OS5 (and unknown builds for safety) use the fork implementations. */
    fun useForkCode(): Boolean = !useUpstreamCode()

    fun label(): String = get().name

}
