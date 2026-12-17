# Roadmap and status

## Done

* Repo created from the old `netRectorClient/example/android-mux-tunnel`, rewritten on ArsPandCore.
* Add-account screen (manual and Base64 import), sign-in with seller / error handling, re-auth mode.
* Home, Usage (sessions placeholder), Plans, About; light/dark; English and Persian with RTL.
* Foreground VPN service + hev-socks5-tunnel bridge, screen on/off tunnel count, notification with Disconnect.
* Manual GitHub workflow builds the 4 ABIs + universal APK (debug and release), optional release publishing.
* Verified: the app builds in CI, and connects with a real account against the **new** ArsPandServer.

## Ready-to-do task: show the traffic of the connection (uploaded / downloaded)

**Status:** the core API exists (ArsPandCore PR "Traffic counters", `arspand_core_uploaded_bytes` /
`arspand_core_downloaded_bytes`, documented in ArsPandCore `docs/ArsPandCore.md` section 5.1). Build the app with a core
ref (`core_ref` of the workflow) that contains it. Only the Android side is missing.

**What the owner wants:** the total downloaded and uploaded data of the current connection (summed over all connected
tunnels) shown in the app.

**API facts you need:** both functions return `unsigned long long`; they count the stream payload of everything the phone's
apps send into / receive from the tunnels since `arspand_core_run` started (all tunnels, UDP included; not handshake, login,
mux headers or TLS); per connection (a new core starts from 0); readable after the stop until `arspand_core_destroy`;
refreshed after each loop slice (up to about a second old); thread-safe, cheap.

**Steps:**
1. `jni/arspand_jni.cpp`: add `coreUploadedBytes(JNIEnv*, jclass, jlong core)` and `coreDownloadedBytes` returning `jlong`
   (use the `NATIVE(jlong, name)` macro; guard a zero handle). Declare both in `ArsPandNative.kt`
   (`@JvmStatic external fun coreUploadedBytes(core: Long): Long`, same for download).
2. `vpn/VpnState.kt`: add `data class TrafficStats(val uploaded: Long, val downloaded: Long, val uploadSpeed: Long, val downloadSpeed: Long)` and a
   `VpnStatus.traffic: StateFlow<TrafficStats>` (zeros when not connected).
3. `vpn/TunnelVpnService.kt`: the existing 1 s poller already runs while connected: read both counters from the core handle,
   compute the speed as `(new - old)` bytes per second, publish. Before `coreDestroy` read the final values and keep them as the
   last session total (show them until the next connect starts), then reset on the next connect. Never read a destroyed handle.
4. UI (`ui/HomeScreen.kt`, in the connected state under the Disconnect button; and the same numbers on the Usage tab as
   "This connection"): two rows "Downloaded" and "Uploaded" with `Format.bytes(...)`, and the current speed `Format.bytes(speed) + "/s"`.
   Add strings (en and fa): `traffic_downloaded`, `traffic_uploaded`, `traffic_this_connection`, `traffic_speed`. Keep the design rules
   of `UI_SPEC.md` (no blue, nothing about the server). Add the section to `UI_SPEC.md` (Home: connected state; Usage: this connection) so
   iOS matches.
5. Optional (ask the owner first): a running total across connections (add each session's final numbers to a value in
   `AccountStore`; reset it on sign out). The server's `profiles[].totalRemaining` stays the real quota.
6. Run the **Android APK** workflow (debug) and read the log; then test on a device: connect, browse, watch the numbers rise;
   disconnect, the last numbers stay; connect again, they start from 0.

**Prompt for a new chat** (paste it with the repo link `https://github.com/crazyfull/ArsPand-Android`):
"Read CLAUDE.md and docs/ROADMAP.md, then do the task 'show the traffic of the connection (uploaded / downloaded)'. The core API is in
ArsPandCore PR #16 (use `core_ref` = `traffic-counters` for the build until it is merged)."

## Open tasks (in order of likely priority)

1. **Sessions in Usage.** Needs the server endpoint (see `SERVER_API.md`), then the core + UI work described there.
2. **Release build check.** Run the workflow with `build_type=release` once, and set up the signing secrets
   (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
3. **Password storage:** move the password from SharedPreferences to the Android Keystore (EncryptedSharedPreferences or
   Keystore-wrapped).
4. **Rename and icon:** when the final name and icon exist, change `app_name` (both `strings.xml`), the launcher icons
   (`mipmap-anydpi-*`, `ic_launcher_foreground`, `ic_notification`, `ic_shield`) and the `applicationId` if needed.
5. **Always-on VPN / reconnect:** reconnect after a network change or boot, and a "Block connections without VPN" hint.
6. **Per-app / split tunnelling** (optional product decision).
7. **Notifications permission UX** (Android 13+): currently asked at the first Connect; a "no" does not block the VPN.
8. **Tests:** unit tests for `ImportCode`, `VpnSnapshot.parse`, `Markdown`, `Format`; an instrumented smoke test.
9. **Accessibility pass** (content descriptions, TalkBack order, font scale), and a tablet / landscape layout.
10. **iOS app:** build it from `docs/UI_SPEC.md` and the same ArsPandCore C API (xcframework; Network Extension notes are
    in `netRectorClient/docs/ios-network-extension-guide.md`). Keep the two UIs identical.

## Known limitations and risks

* The core's HTTP call and the tunnels share the account's password; after a password change the app must sync again
  (it does so on a refused login) and recreate the core handle.
* A handshake shorter than 9 bytes with no 0xFF byte can be mistaken by the server for the start of an auth packet
  (documented in ArsPandServer `docs/PROTOCOL.md`).
* The auth packet is obfuscation, not encryption; the password is protected by TLS only on `https` sync and `tls` tunnels.
  With a plain `tcp` tunnel the login packet is not encrypted.
* The Android build was not run on many devices; Android 14+ behaviour (foreground service type) is untested because
  targetSdk is 33.
* ArsPandServer authenticates by `--user` entries or accepts all; RADIUS (libEZRadius) with accounting comes later, and
  RizWEB will be added to the server for it.
