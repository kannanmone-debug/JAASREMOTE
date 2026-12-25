# JAAS Remote TV Companion — Local Protocol v1

This document describes the private local-network protocol between the **JAAS Remote** phone app (`com.jaas.remote`) and the standalone **JAAS Remote TV Companion** Android TV app (`com.jaas.remote.tvcompanion`).

No cloud services, accounts, ADB, or developer options are required during normal operation.

---

## 1. Transport, Discovery & Framing

- **Transport:** Encrypted TLS over TCP (self-signed RSA-2048 X.509 certificate generated on the TV with `SERVER_AUTH` EKU; pinned by SHA-256 fingerprint on the phone at pairing time).
- **Default Port:** TCP `6490`
- **Service Discovery:** Android NSD / mDNS type `_jaascompanion._tcp.`, service name `JAAS-TV-Companion`
- **Network Scope:** Accepts private LAN, link-local, and loopback addresses only (`isSiteLocalAddress || isLinkLocalAddress || isLoopbackAddress`). Public WAN peers are rejected before reading any payload.
- **Framing:** Each request and response is a single length-prefixed UTF-8 JSON message:
  - 4-byte big-endian signed integer length `N`
  - `N` bytes of UTF-8 JSON payload
- **Size Limits:**
  - Maximum request frame: `64 KB`
  - Maximum response frame: `2 MB`
  - Maximum app icon PNG payload: `64 KB` (bounded 48px–96px PNG)

---

## 2. Security & Authentication Model

1. **User-controlled TV service:** The Companion service only runs when explicitly started from the TV UI (persistent Android foreground notification with a **Stop Service** button).
2. **One-time pairing code:**
   - Rotating 6-digit numeric code displayed on the TV screen.
   - Expires after 5 minutes.
   - Automatically locks after 5 consecutive failed attempts (user must generate a new code on TV).
   - Rotates immediately after a successful pairing so a code can never be replayed.
3. **Token issuance & storage:**
   - On successful pairing, the TV generates a 32-byte cryptographically random URL-safe Base64 Bearer token and returns it **once**.
   - The TV persists **only the SHA-256 hash** of the token (never plaintext) inside `noBackupFilesDir`, alongside the TLS private key encrypted with an Android Keystore AES-256-GCM master key.
   - The phone pins the TV certificate's SHA-256 fingerprint and encrypts its saved token with Android Keystore AES-256-GCM.
   - Constant-time comparison (`MessageDigest.isEqual`) is used for both pairing codes and token hashes.
4. **Input & launch validation:**
   - Every package name is strictly validated against `^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$` (max 180 chars, no `..`, `/`, or `\`).
   - Only launchable apps discovered via `CATEGORY_LEANBACK_LAUNCHER` or `ACTION_MAIN + CATEGORY_LAUNCHER` are exposed and permitted to launch.
   - If `launchActivity` is provided in `LAUNCH_APP`, it must match the discovered launch activity for that package.
5. **No sensitive logging:** Pairing codes, private keys, certificates, and auth tokens are never logged.

---

## 3. Protocol Envelope

### Request
```json
{
  "version": 1,
  "op": "GET_INSTALLED_APPS",
  "authToken": "<32-byte-random-token-omit-for-public-ops>"
}
```

### Success Response
```json
{
  "version": 1,
  "ok": true,
  "data": { ... }
}
```

### Error Response
```json
{
  "version": 1,
  "ok": false,
  "errorCode": "ERR_UNAUTHORIZED",
  "error": "Authentication required."
}
```

### Standard Error Codes
| Code | Meaning |
| --- | --- |
| `ERR_INVALID_REQUEST` | Malformed JSON or oversized/invalid frame |
| `ERR_UNSUPPORTED_VERSION` | `version` is not `1` |
| `ERR_UNAUTHORIZED` | Missing, invalid, or revoked Bearer token |
| `ERR_INVALID_PACKAGE` | Package name failed strict regex validation |
| `ERR_APP_NOT_FOUND` | Requested package is not installed / discovered on TV |
| `ERR_APP_NOT_LAUNCHABLE` | No valid launch activity or activity mismatch |
| `ERR_LAUNCH_FAILED` | TV failed to start the resolved launch intent |
| `ERR_PAIRING_INVALID` | Wrong or expired 6-digit pairing code |
| `ERR_PAIRING_LOCKED` | Pairing code locked after 5 failed attempts |
| `ERR_UNKNOWN_OP` | Operation name not recognized |
| `ERR_INTERNAL` | Unexpected internal companion error |

---

## 4. Supported Operations

### Public Operations (No `authToken`)

#### `GET_PUBLIC_INFO`
Returns device identity and certificate fingerprint used during initial pairing confirmation.
- Response `data`: `deviceId`, `deviceName`, `model`, `protocolVersion`, `certFingerprint`, `running`.

#### `PAIR_REQUEST`
- Request fields: `code` (6 digits), `clientId`, `clientName`.
- Response `data`: `paired` (`true`), `authToken` (returned once), `deviceId`, `deviceName`, `model`, `certFingerprint`.

### Authenticated Operations (`authToken` required)

#### `GET_COMPANION_STATUS`
- Response `data`: `deviceId`, `deviceName`, `model`, `running`, `protocolVersion`, `appCount`, `pairedCount`, `timestampMs`.

#### `GET_INSTALLED_APPS`
Returns cached/current list of real launchable TV applications discovered via `PackageManager`.
- Response `data`: `apps[]`, `refreshedAtMs`.
- Each app item:
  - `packageName` (String)
  - `appName` (String)
  - `launchActivity` (String)
  - `category` (String: `Video`, `Audio`, `Games`, `News`, `Social`, `Productivity`, `Photos`, `Maps`, or `Apps`)
  - `isSystemApp` (Boolean)
  - `isInstalled` (Boolean)
  - `installedAtMs` (Long)
  - `updatedAtMs` (Long)
  - `iconVersion` (Int)

#### `REFRESH_APP_LIST`
Forces a fresh `PackageManager` scan on the TV and reports install/uninstall deltas.
- Response `data`: `apps[]`, `addedCount`, `removedCount`, `refreshedAtMs`.

#### `GET_APP_DETAILS`
- Request fields: `packageName`.
- Response `data`: `app` (same schema as `GET_INSTALLED_APPS` element).

#### `GET_APP_ICON`
- Request fields: `packageName`.
- Response `data`: `packageName`, `mimeType` (`"image/png"`), `iconBase64`, `sizeBytes`.

#### `LAUNCH_APP`
- Request fields: `packageName`, optional `launchActivity`.
- Response `data`: `launched` (`true`), `packageName`, `activity`.

---

## 5. Xiaomi Mi Box 4K (`MIBOX4`) Installation & Pairing Guide

1. **Install Phone App:** Install `app-debug.apk` (`com.jaas.remote`) on your Android phone.
2. **Sideload TV Companion:** Transfer `tvcompanion-debug.apk` (`com.jaas.remote.tvcompanion`) to your Xiaomi Mi Box 4K (via USB flash drive, Send Files to TV, or any TV file manager) and install it. No permanent developer options or ADB is needed after sideloading.
3. **Start Companion on TV:**
   - Open **JAAS Remote TV Companion** on your Mi Box 4K (visible in the Android TV launcher banner row).
   - Select **Start Service** using your Mi Box remote.
   - Note the displayed **TV IP address**, **port (`6490`)**, and **6-digit pairing code**.
4. **Pair from Phone:**
   - Connect your phone and Mi Box 4K to the **same private Wi-Fi network**.
   - Open **JAAS Remote** on your phone, tap **Apps** (from the Favourite Apps strip on the remote screen).
   - Tap **Pair Companion**, pick your discovered Mi Box 4K (or enter the IP and port `6490` manually), enter the 6-digit code, and confirm.
   - Your real installed TV apps and icons sync automatically and stay cached offline in Room.
5. **Unpair / Stop Anytime:**
   - On TV: tap **Stop Service** (in the app or persistent notification) or **Unpair All** to revoke all paired tokens immediately.
   - On Phone: open **Companion** in the Apps screen to disconnect or forget the TV credentials and local cache.
