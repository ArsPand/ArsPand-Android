package io.github.crazyfull.arspand

/**
 * What the app knows about itself. The version has ONE source, version.properties in the repository root: Gradle puts it
 * into the APK (versionName / versionCode) and into BuildConfig; this object is the only place the Kotlin code reads it from,
 * for the screen and for the server (ArsPandNative.createAuth sends it with every sync).
 */
object AppInfo {
    val versionName: String = BuildConfig.VERSION_NAME
    const val PLATFORM = "android"
}
