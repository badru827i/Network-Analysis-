# Network Analysis 3.0 — Audit, Architecture & Security Specification

## 1. Repository Baseline Note
The target repository (`badru827i/Network-Analysis-`) initially contained only a 19-byte `README.md` (commit `be2bc55d50f38a2af41643f682b9a2fe957f78bd`). No pre-existing Android source code, manifests, Gradle files, or APK artifacts were present. This codebase establishes the complete, production-ready **Network Analysis UI/UX 3.0** Android application from the ground up with full GitHub Actions CI/CD APK compilation.

## 2. Application & SDK Profile
- **Application ID:** `com.badru827i.networkanalysis` (debug builds append `.debug`)
- **Min SDK:** API 26 (Android 8.0) — full Android 10–15 compatibility
- **Target / Compile SDK:** API 35 (Android 15)
- **Language / UI Stack:** Kotlin 2.0.21 + Jetpack Compose (Material 3 BOM `2024.10.01`)
- **JDK / Gradle / AGP:** JDK 17 / Gradle 8.9 / Android Gradle Plugin 8.7.3

## 3. Permissions & Network Security Posture
| Control | Status | Details |
| :--- | :--- | :--- |
| `INTERNET` | Declared | Required for TCP socket RTT probes, DNS lookup, HTTPS/TLS inspection, and bounded speed test |
| `ACCESS_NETWORK_STATE` | Declared | Used by `ConnectivityMonitor` (`NetworkCallback`) to track link state, VPN, DNS, MTU, and validation |
| `ACCESS_WIFI_STATE` | Declared | Used to inspect Wi-Fi RSSI/frequency metadata safely without crashing if location permission is absent |
| Cleartext Traffic | Blocked | `android:usesCleartextTraffic="false"` and `res/xml/network_security_config.xml` set `cleartextTrafficPermitted="false"` |
| Trust Anchors | System Only | Standard system CAs only; no trust-all SSL bypasses |
| Secrets Handling | Clean | Zero hardcoded API keys, OAuth secrets, or keystores; `GOOGLE_WEB_CLIENT_ID` is injected via Gradle property / GitHub Secrets |

## 4. Authentication Architecture (Google Sign-In)
- Uses **Android Credential Manager** (`androidx.credentials:credentials:1.3.0`) + **Google ID library** (`googleid:1.1.1`) without requiring `google-services.json`.
- Reads `BuildConfig.GOOGLE_WEB_CLIENT_ID` from `-PGOOGLE_WEB_CLIENT_ID=...` (configured as GitHub Repository Secret `GOOGLE_WEB_CLIENT_ID`).
- When unconfigured, the app never crashes or blocks diagnostics — users can immediately select **Continue as Local Operator** while seeing clear OAuth configuration status.
- To enable Google Sign-In on a device:
  1. Create a Web OAuth 2.0 Client ID and an Android OAuth 2.0 Client ID (`com.badru827i.networkanalysis.debug`) in Google Cloud Console.
  2. Copy the debug APK SHA-1 fingerprint from the GitHub Actions **Summary** tab.
  3. Add the Web Client ID as GitHub Secret `GOOGLE_WEB_CLIENT_ID` and re-run the workflow.

## 5. UI/UX 3.0 Design Tokens
- **Dark Mode:** Midnight gradient `#050817` → `#0D1330`, translucent glass fill `#A616214A` / `#880D1432`, glowing gradient borders (`#38BDF8` → `#8B5CF6`).
- **Light Mode:** Frost gradient `#F2F6FF` → `#E7EEFF`, frosted white glass cards, crisp indigo/purple border strokes.
- **Core Accents:** Indigo `#6366F1`, Electric Blue `#38BDF8`, Deep Blue `#2563EB`, Purple Neon `#A855F7`.
- **Semantic Colors:** Online/OK `#10B981`, Warning `#F59E0B`, Critical/Error `#EF4444`.
- **Screens:** Splash, Login/Auth, Overview Dashboard (health gauge, live traffic sparkline, routing info, history), Diagnostics Suite (TCP Ping, DNS, HTTPS/TLS, bounded 2 MB Speed Test), Security Audit (runtime checks + X.509 cert snapshot), Settings (System/Dark/Light theme, defaults, timeout slider, history toggle, build info).
