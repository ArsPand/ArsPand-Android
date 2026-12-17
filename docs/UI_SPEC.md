# ArsPand UI specification (Android and iOS)

The Android app (Jetpack Compose) and the iOS app (SwiftUI) must look and behave the same. This file is the shared
contract: tokens, screens, texts and rules. Change it first, then both apps.

## Rules

1. **No blue** anywhere. The palette is graphite / warm grey, green for "connected", amber for warnings, red for errors.
2. **The server details are private.** The address, port, protocol and SNI of a server entry are never shown, logged in the
   UI, or copied to the clipboard. A server is shown by its name, a flag and the country code only.
3. **The name and the icon are placeholders.** The name lives in one place per app (Android: `app_name` in
   `res/values*/strings.xml`; iOS: the display name and `Localizable.strings`). The icon is `ic_shield` / one asset.
4. Light and dark themes, English and Persian (RTL) from the start. Texts come from string resources, never inline.
5. The password is never shown after it is entered, never logged, and stored only in the app-private store.

## Tokens

| Token | Light | Dark |
|---|---|---|
| background | `#F6F5F3` | `#121212` |
| surface (cards) | `#FFFFFF` | `#1C1C1E` |
| surface muted / track | `#ECEAE6` | `#2A2A2C` |
| outline | `#E0DDD8` | `#38383A` |
| primary (buttons, selection) | `#2B2B2E` | `#ECECEC` |
| on primary | `#FFFFFF` | `#121212` |
| text | `#1C1B1F` | `#ECECEC` |
| text muted | `#6B6862` | `#A1A09C` |
| success (connected) | `#2E9E5B` | `#46C07A` |
| warning | `#D98E04` | `#F0A826` |
| error | `#C93B3B` | `#F2706F` |

The exact values are in `ui/Theme.kt`; keep this table equal to it.

Shape: cards 16 pt radius, buttons fully rounded, 1 pt outline, no shadows. Spacing: 20 pt screen margin, 16 pt between
cards, 16 pt inside cards. Type: the platform font; titles semibold; body 14-16 pt.

## Screens

### Add account (shown while there is no account, and again when the password is refused)

- Title and one-line subtitle. A two-segment control: **Manual** | **Import code**.
- Manual: Server (`host`, `host:port` or `https://host:port`; default port 443), Username, Password (show/hide). Button
  **Sign in**.
- Import code: a multi-line field for a Base64 JSON `{server, username, password[, seller]}`, a **Paste** button
  (reads the clipboard) and **Sign in**. A raw JSON is accepted too.
- Errors are shown under the form in plain words: wrong user/password, account disabled, too many attempts, no network,
  server error. A server that needs a seller name opens a dialog asking for it.
- Re-auth mode (password refused by the server): the server and username are kept and shown, only the password is asked.
  **Use another account** clears everything.

### Home

1. Header: the app mark, name, tagline, and a bell with a dot when there are notices.
2. Account card: avatar, username, Active / Disabled, and the number of shared users.
3. Plan card: plan name, "Expires in N days" (or Expired / waiting / no time limit), the end date, and a ring with the
   traffic left in the middle (green when unlimited, amber under 25%, red under 10%).
4. Warning cards: account disabled; plan expired.
5. Servers: a radio list of name + flag + country code. Selecting stores the choice. The list is locked while connecting
   or connected. A refresh button syncs the account again.
6. Connect button: **Connect** (idle) / spinner + "Connecting..." (tap to cancel) / green **Disconnect** with the elapsed
   time (connected). A failure shows one line in red under the button.
7. Notice banner: the newest notice (title and first line); tapping opens a dialog with all notices in the Markdown
   subset of the API. Showing them reports them as seen.

### Usage

- Traffic card: ring plus Used, Remaining, Total (or Unlimited).
- Time left, and the download / upload limits when the plan has them.
- **Sessions**: the list of the user's connections. Until the server has the API, an empty state: "Your sessions will
  appear here".

### Plans

Every plan of the account, active first: name, status chip (Active green, Waiting amber, Expired grey), traffic
(left of total), valid-for, started, and the end or expiry date.

### About

App mark, name, version, engine API version; the signed-in account with **Refresh** and **Sign out** (confirmation
dialog); **Copy the diagnostic log**.

### Navigation

Bottom bar with four tabs: Home, Usage, Plans, About. The selected tab has a muted-surface indicator, not a colored one.

## Behaviour both apps share

- Every time the app comes to the foreground it syncs the account (the core also syncs on a timer from the server's
  `refreshIntervalSeconds`).
- A refused password (`invalid_credentials` on a refresh) disconnects the tunnel, deletes the saved data, keeps the
  server and username and returns to the Add account screen in re-auth mode.
- A disabled account keeps its data and shows the warning card.
- The screen on/off state is passed to the core, which opens `maxTunnels` tunnels with the screen on and `minTunnels`
  with the screen off.
- DNS: the core uses the `settings.dns` of the server for its own name resolution; the tunnel's DNS inside the VPN is
  the app's job (Android: `198.18.0.2` mapped by the tunnel; iOS: the same in `NEPacketTunnelNetworkSettings`).
