# Roadmap and status

## Done

* Round 2 fixes: a waiting plan lets the user connect (and the app asks again every 30 s while no plan is usable), the server
  row is name + flag, "Connecting… N s" with a hint, the loading page stays on failure (Try again / Continue with saved data),
  the bell dot clears once the notices were opened, the app version (`version.properties` -> UI, APK, API), and the app
  follows the phone's light/dark theme.
* UI redesign: dark theme, a Connected page, a loading page at start, Connect pinned at the bottom, notices on top, plan-aware
  account state, red Expired badge and "used of total" on Plans, Account tab (user info + Sign out only), small-screen layout,
  errors above the keyboard on the login screen (`docs/UI_SPEC.md` is the contract).
* Repo created from the old `netRectorClient/example/android-mux-tunnel`, rewritten on ArsPandCore.
* Add-account screen (manual and Base64 import), sign-in with seller / error handling, re-auth mode.
* Home, Usage (sessions placeholder), Plans, About; light/dark; English and Persian with RTL.
* Foreground VPN service + hev-socks5-tunnel bridge, screen on/off tunnel count, notification with Disconnect.
* Manual GitHub workflow builds the 4 ABIs + universal APK (debug and release), optional release publishing.
* Verified: the app builds in CI, and connects with a real account against the **new** ArsPandServer.

## Traffic of the connection (uploaded / downloaded)

**Done on the Connected page.** The JNI (`coreUploadedBytes` / `coreDownloadedBytes`), `VpnStatus.traffic` and the two
numbers on `ConnectedScreen` are in. **The build needs an ArsPandCore that has the traffic counters** (`arspand_core_uploaded_bytes`
/ `arspand_core_downloaded_bytes`, ArsPandCore PR #16, documented in ArsPandCore `docs/ArsPandCore.md` section 5.1): the
workflow default (`core_ref` = `master`) is enough once that PR is merged; before that use the PR branch.

Still open (optional): the current speed (bytes per second from the 1 s poller), the same numbers as "This connection" on the
Usage tab, and a running total across connections (ask the owner first; the server's `profiles[].totalRemaining` stays the real
quota).

## Open tasks (in order of likely priority)

1. **Show the real time of the next connect try.** The core retries by itself (0.5 s, doubling to 10 s; 30 s after a refused login) but does not tell the app when. Add a core API (attempt number and time of the next try) so the Connecting button can count down instead of the generic hint.
2. **MikroBase must document and handle `platform` / `appVersion`** in `docs/VPN_APP_API.md` (needs ArsPandCore PR "Send the app platform and version" merged).
3. **Sessions in Usage.** Needs the server endpoint (see `SERVER_API.md`), then the core + UI work described there.
4. **Release build check.** Run the workflow with `build_type=release` once, and set up the signing secrets
   (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
5. **Password storage:** move the password from SharedPreferences to the Android Keystore (EncryptedSharedPreferences or
   Keystore-wrapped).
6. **Rename and icon:** when the final name and icon exist, change `app_name` (both `strings.xml`), the launcher icons
   (`mipmap-anydpi-*`, `ic_launcher_foreground`, `ic_notification`, `ic_shield`) and the `applicationId` if needed.
7. **Always-on VPN / reconnect:** reconnect after a network change or boot, and a "Block connections without VPN" hint.
8. **Per-app / split tunnelling** (optional product decision).
9. **Notifications permission UX** (Android 13+): currently asked at the first Connect; a "no" does not block the VPN.
10. **Tests:** unit tests for `ImportCode`, `VpnSnapshot.parse`, `Markdown`, `Format`; an instrumented smoke test.
11. **Accessibility pass** (content descriptions, TalkBack order, font scale), and a tablet / landscape layout.
12. **iOS app:** build it from `docs/UI_SPEC.md` and the same ArsPandCore C API (xcframework; Network Extension notes are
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
