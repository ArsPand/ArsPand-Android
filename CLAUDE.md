# ArsPand-Android: start here

This file is for a new Claude session (or a new developer) that is given only the link of this repository. Read it
first, then the documents it points to. Nothing else is needed to continue the work.

## What this is

The Android app of the **ArsPand** VPN product (the name and icon are placeholders; they will change). Kotlin +
Jetpack Compose UI, a foreground `VpnService`, and a JNI bridge to **ArsPandCore** (the shared C++ core of all ArsPand
apps: iOS, Android, desktop). The owner is Mojtaba (GitHub: `crazyfull`).

```
user  ->  Compose UI  ->  Repository (account, servers, notices)  ->  ArsPandCore  ->  ArsPandServer
                          TunnelVpnService (TUN)  ->  hev-socks5-tunnel  ->  SOCKS5 on loopback  ->  ArsPandCore tunnels
```

## Documents

| File | What it holds |
|---|---|
| `docs/ARCHITECTURE.md` | how the app is built: layers, files, the JNI bridge, threads, data flow, build chain |
| `docs/SERVER_API.md` | the sync API the app uses and how each field is used (the source of truth is MikroBase `docs/VPN_APP_API.md`) |
| `docs/UI_SPEC.md` | the design contract shared with the future iOS app: tokens, screens, texts, rules |
| `docs/ROADMAP.md` | what is done, what is open, known problems, the next tasks |
| `README.md` | build and CI instructions |

## The ecosystem (all under github.com/crazyfull)

| Repo | Visibility | Role |
|---|---|---|
| **ArsPandCore** | private | static core library + C API (`src/ArsPandCore.h`) + CLI. Dependencies: netRectorClient, RizWEB, patched BoringSSL. CI builds Linux/macOS/Windows (x86_64, arm64) and Android (4 ABIs). |
| **ArsPandServer** | public | the tunnel server (was `mux-tunnelServer`). Accepts any handshake, then the auth packet, then the mux. RADIUS (libEZRadius) will be added later. |
| **netRectorClient** | public | portable poll-based network library used by the core (sockets, TLS wrapper). |
| **RizWEB** | public | HTTP client used by the core's `AuthClient`. |
| **netRector** | public | the Linux epoll library (the server side uses it). |
| **MikroBase** | public | the panel (MikroTik user management). `docs/VPN_APP_API.md` defines the API this app calls. |
| **ArsPand-Android** | private | this repo. |

ArsPandCore and this app depend on one **patched BoringSSL** (adds `SSL_set_record_protocol_version` and
`TLS_CL_VERSION`). ArsPandCore applies the patch itself during its build; this app never builds BoringSSL.

## Rules the owner has set (follow them)

1. **UI rules:** no blue anywhere; the server's address, port, protocol and SNI are private and never shown, logged in
   the UI or copied; the app name and icon live in one place each; English and Persian (RTL) strings together.
2. **Reply language:** the owner writes Finglish (Persian in Latin letters) and wants replies in **Persian script**.
   Docs, README and code comments in the repos are **English**.
3. **GitHub Actions are manual** (`workflow_dispatch`) in every repo. Do not add push or PR triggers.
4. **The owner merges PRs himself.** Open a PR, never merge it. Work on a branch; `master` is the owner's.
5. Commit messages and PR bodies end with the attribution lines the session gives (Co-Authored-By and the session link).
6. Passwords are never logged, TLS verification is never disabled.
7. Do not reveal the owner's private data (email, addresses) in any file.

## Working in this repo

* **There is no local Android build in Claude's sandbox** (Google and Maven hosts are blocked). The only compile check is
  **GitHub Actions: Actions -> Android APK -> Run workflow**. Run it after every change and read the log
  (`gh api repos/crazyfull/ArsPand-Android/actions/runs/<id>/jobs`, then the job's logs) before reporting success.
  A run takes about 12 minutes (the core is built for 4 ABIs first).
* The workflow **Android APK** needs the secret `ARSPAND_CORE_TOKEN` (a token that can read the private ArsPandCore). It exists now.
  When ArsPandCore is public, **Android APK (public core)** (`android-public-core.yml`) builds the same without any token. A new
  workflow file can only be run from Actions after it is on `master` (the owner merges the PR first).
* Quick JNI syntax check on the host: compile `app/src/main/jni/arspand_jni.cpp` with `g++ -fsyntax-only -fpermissive`
  with a stub `android/log.h`, the JDK's `jni.h` and `ArsPandCore/src` on the include path (the JDK's
  `AttachCurrentThread(void**)` differs from the NDK's `JNIEnv**`, hence `-fpermissive`).
* The `third_party/hev-socks5-tunnel` submodule is only a gitlink in the sandbox; `git status` shows it as deleted when
  the directory is absent. That is not a change; do not "fix" it.
* Check that every `R.string`, `R.plurals`, `R.drawable` used in Kotlin exists in both `values` and `values-fa` (there
  was a script for it; the rule is simple: same keys in both languages).
* A passing build is not a working VPN. Test on a device with a real account.

## Testing history worth knowing

* The first real device test failed with "tunnel connection closed while waiting for the answer to the login
  (error 110)" for every tunnel. The cause was an **old ArsPandServer** that did not know the auth step. With the
  new server it worked. If you see that log again, first check the server version.
