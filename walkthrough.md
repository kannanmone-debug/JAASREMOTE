# Security Summary

JAAS Remote and JAAS Remote TV Companion were reviewed for local-network safety, encrypted pairing storage, command dispatch boundaries, and widget broadcast handling. The app stays strictly offline and local-network only, with backups disabled, unencrypted HTTP traffic disabled, no cloud analytics or ad SDKs, and no Bluetooth permissions requested.

During this review, three concrete hardening improvements were applied:

1. **Trusted certificate pinning from the TLS handshake (`CompanionClient.kt`):** Pairing now prioritizes the SHA-256 fingerprint captured directly from the server's actual TLS certificate during the handshake rather than trusting a fingerprint echoed inside the JSON response body. If neither source provides a valid fingerprint, pairing fails closed.
2. **Phone-side local-network restriction before TLS or credentials are sent (`CompanionProtocolCodec.kt`, `CompanionClient.kt`):** Before starting the TLS handshake or sending any pairing code or saved auth token, the phone client now verifies that the resolved destination IP address belongs to a private LAN, link-local, or loopback range.
3. **Widget broadcast instance verification (`JaasWidgetProviders.kt`):** Before handling remote-command or app-launch broadcasts, each widget provider now verifies that `EXTRA_APPWIDGET_ID` matches a real, currently active widget instance registered with Android's `AppWidgetManager`.

Additional lifecycle hardening in `TvConnectionManager.kt` and `AndroidTvRemoteConnection.kt` ensures that cancelled, superseded, or disconnected sessions cannot commit stale sockets, trigger stray reconnects, or mutate active connection state.

## PoC Verification

1. **Spoofed pairing certificate fingerprint (fixed):**
   - Scenario: A rogue host answers `PAIR_REQUEST` over TLS with its real cert `A` while returning a different `certFingerprint: B` in the JSON body.
   - Verification: In `CompanionClient.pair()`, `capturedFingerprint` (derived from `leaf.encoded` inside `checkServerTrusted`) is selected first, so the app pins `A` (the actual TLS peer certificate) instead of `B`. If no fingerprint is available, pairing throws `IllegalStateException`.
2. **Public IP connection attempt from companion client (fixed):**
   - Scenario: A stale or manually entered host resolves to a public WAN address (for example `8.8.8.8` or `1.1.1.1`).
   - Verification: Immediately after `s.connect(...)` and before `s.startHandshake()`, `CompanionClient.executeTlsRequest()` checks `CompanionProtocolCodec.isLocalNetworkAddress(s.inetAddress)` and throws `SecurityException` for non-local addresses. Unit tests in `P5FinalHardeningAndQaTest` verify public IPs are rejected while private LAN (`192.168.1.50`, `10.0.0.2`), link-local (`169.254.1.5`), and loopback (`127.0.0.1`) addresses are accepted.
3. **Forged or stale widget broadcast (fixed):**
   - Scenario: An external component sends `ACTION_SEND_COMMAND` or `ACTION_LAUNCH_APP` with a missing or inactive `EXTRA_APPWIDGET_ID`.
   - Verification: `BaseJaasWidgetProvider.onReceive()` checks `isActiveWidgetInstance(context, intent)` against `AppWidgetManager.getInstance(context).getAppWidgetIds(...)` and returns immediately without touching `TvConnectionManager` or `TvAppLibraryRepository` if the ID is missing or inactive.
4. **Package name & manifest protections (verified):**
   - `CompanionProtocolCodec.isValidPackageName()` rejects blank names, path traversal (`..`, `/`, `\`), and shell/SQL-like characters.
   - `AndroidManifest.xml` keeps `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, and zero `BLUETOOTH*` permissions declared.
