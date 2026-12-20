# Server API as the app uses it

Source of truth: MikroBase `docs/VPN_APP_API.md`. The core (`AuthClient`) makes the call; the app reads the result through
`arspand_auth_data_json`. This file only records how the app uses each part.

## Request

`POST https://<server>/api/client/v1/sync` with `{"username","password","etag"?,"seller"?,"platform"?,"osVersion"?,"appVersion"?,"coreVersion"?}`. `server` is what the user
types: `host`, `host:port` (default 443) or `https://host:port/path`. The core verifies the TLS certificate; the password
is never logged. Redirects are not followed.

Optional fields that tell the panel who asks (also sent with `notices/seen`): `platform` (`"android"`), `osVersion`
(`"Android 14 (API 34)"`), `appVersion` (the app's `versionName`, e.g. `"0.1.0"`) and `coreVersion` (the ArsPandCore inside the
app, added by the core itself, e.g. `"1.0.0"`). The same data is in the request header `User-Agent: ArsPand/0.1.0 (android;
Android 14 (API 34)) core/1.0.0`. The app sets the first three once with `arspand_auth_set_client_info` (ArsPandCore PR
"Send the app platform and version"). The panel (MikroBase `docs/VPN_APP_API.md`) must document and may store them; a server
that does not know them ignores them.

## Result codes (`arspand_auth_*` callbacks)

| Code | Meaning | App behaviour |
|---|---|---|
| OK | signed in or refreshed | publish the snapshot |
| INVALID_CREDENTIALS (401) | wrong user or password | at sign-in: show the error; on a refresh: stop the tunnel, delete data, keep server and username, show the re-auth screen |
| ACCOUNT_DISABLED (403) | account disabled | keep the data, show the warning card, Connect disabled |
| SELLER_REQUIRED (409) | the panel needs a seller name | ask for it in a dialog, sign in again with `seller` |
| TOO_MANY_ATTEMPTS (429) | rate limit | say so, no automatic retry loop |
| BAD_REQUEST, SERVER_ERROR, NETWORK_ERROR | transient | keep the old data, show "could not refresh" |

## `data` fields

* `etag`, `serverTime` (Unix seconds; the app uses `max(serverTime, now)` for "is this notice still valid"),
  `changed` (false = nothing new, the core keeps the old data).
* `account`: `username`, `enable`, `sharedUsers`, `profiles[]` (`id`, `profileId`, `name`, `nameForUsers`, `status`
  = active | waiting | expired, `assignedAt`, `startedAt`, `expiresAt`, `endedAt`, `remainingSeconds` (-1 unlimited),
  `validitySeconds`, `totalLimit`, `totalRemaining`, `downloadLimit/Remaining`, `uploadLimit/Remaining`, `rateLimit`,
  `rateUpload`, `rateDownload`). The app shows `nameForUsers` when it is set.
* `settings`: `dns` (used by the core for name resolution; empty = system), `refreshIntervalSeconds` (the core's timer).
* `configs[]`: `id`, `name`, `host`, `port`, `country`, `protocol` (tcp | tls), `sni`, `header` (Base64 raw handshake),
  `udpOverTcp`, `minTunnels`, `maxTunnels`. **Only `id`, `name`, `country` reach the UI.** The rest is used by the core
  when the app calls `coreCreate(auth, configId, ...)`.
* `notices[]`: `id`, `title`, `body` (Markdown subset: headings, bold, italic, strike, code, links http/https/tg/mailto,
  bullets, quotes), `format`, `direction` (auto | ltr | rtl), `maxViews`, `endsAt`. Showing a notice is reported with
  `arspand_auth_mark_notices_shown` (the server counts views against `maxViews`).

Unknown fields are kept in the raw JSON, so a new server field needs no new core.

## Not in the API yet

**Sessions** (the Usage tab). The MikroBase user panel has `/api/sessions` (id, startedAt, lastUpdate, endedAt, framedIp,
downloadBytes, uploadBytes, active). The app needs a client endpoint such as `POST /api/client/v1/sessions` with the
same credentials. When the owner adds it: extend the core (`AuthClient` + C API + JNI), add `SessionsApi`/model in
`data/`, and replace the empty state in `UsageScreen` with the list (columns like the panel: started, duration, IP,
download, upload, state).
