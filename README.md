# Network Analysis — Android UI/UX 3.0

Aplikasi Android diagnostik rangkaian moden berasaskan **Kotlin + Jetpack Compose + Material 3** dengan reka bentuk **Glassmorphism UI/UX 3.0** (tema Gelap & Cerah, aksen Indigo, Electric Blue, dan Purple), dilengkapi templat aliran kerja **GitHub Actions CI/CD** untuk ujian automatik, semakan lint, binaan APK Debug, dan binaan **APK Release bertandatangan keystore**.

## Ciri-Ciri Utama
- **Overview Dashboard:** Tolok kesihatan rangkaian (`HealthRadialGauge`), status sambungan masa nyata (`Wi-Fi`, `Cellular`, `Ethernet`, `VPN`, `Validated`), graf trafik langsung (`TrafficStats` setiap 2 saat), maklumat IP/Gateway/DNS/MTU/Private DNS, dan sejarah diagnostik.
- **Diagnostics Suite (4 Alat Sebenar):**
  - **TCP Ping:** Ujian latensi soket TCP (tanpa perlu root/ICMP) dengan bacaan Min/Avg/Max, Jitter, Packet Loss, dan graf sparkline.
  - **DNS Lookup:** Carian rekod IPv4 & IPv6 serta masa resolusi DNS.
  - **HTTPS & TLS Probe:** Pemeriksaan kod status HTTP, protokol, kependaman, versi TLS, Cipher Suite, dan sijil X.509 menggunakan OkHttp 4.12.
  - **Bounded Speed Test:** Ujian muat turun terhad 2 MB dari Cloudflare Edge (boleh dibatalkan bila-bila masa).
- **Security Audit:** Semakan runtime keizinan (`INTERNET`, `ACCESS_NETWORK_STATE`), sekatan trafik cleartext HTTP, status Private DNS (DoT), VPN, dan tempoh sah sijil TLS.
- **Google Sign-In (Credential Manager):** Sedia diaktifkan melalui GitHub Secret `GOOGLE_WEB_CLIENT_ID` tanpa menyimpan sebarang rahsia dalam kod sumber. Mod **Local Operator** tersedia untuk penggunaan segera.
- **UI/UX 3.0 Responsive:** Sokongan mod **System / Dark / Light**, `enableEdgeToEdge()`, pengendalian papan kekunci `imePadding()`, serta navigasi bar bawah kaca terapung.

## Struktur Projek
```text
Network-Analysis-/
├── ci/android-ci.yml                  # Pindahkan ke .github/workflows/android-ci.yml
├── docs/ARCHITECTURE_AUDIT.md
├── gradle/wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/ (drawable, mipmap-anydpi-v26, values, xml)
        │   └── java/com/badru827i/networkanalysis/
        │       ├── data/ (model, local, network, auth)
        │       └── ui/ (theme, components, navigation, state, screens)
        └── test/java/com/badru827i/networkanalysis/
```

## Muat Turun APK daripada GitHub Actions
1. Pindahkan `ci/android-ci.yml` ke `.github/workflows/android-ci.yml`.
2. Buka tab **Actions** dalam repositori ini dan pilih workflow **Android CI/CD — Test & Build APK**.
3. Klik run terkini yang berjaya (**hijau**).
4. Di bahagian **Artifacts**:
   - **`network-analysis-v3-debug-apk`** — APK debug.
   - **`network-analysis-v3-release-apk`** — APK release bertandatangan (apabila 4 secrets keystore telah diset).
   - **`network-analysis-v3-release-mapping`** — Fail mapping R8/ProGuard.
   - **`test-and-lint-reports`** — Laporan ujian unit & lint.

## Mengaktifkan Release APK Bertandatangan Keystore (GitHub Secrets)
1. Jana keystore `.jks` di luar folder repo (supaya tidak ter-commit).
2. Tukar fail keystore kepada teks Base64 satu baris.
3. Buka **Settings → Secrets and variables → Actions** dan tambah 4 secrets ini:
   - `ANDROID_KEYSTORE_BASE64` — kandungan Base64 fail keystore
   - `ANDROID_KEYSTORE_PASSWORD` — kata laluan keystore
   - `ANDROID_KEY_ALIAS` — nama alias kekunci
   - `ANDROID_KEY_PASSWORD` — kata laluan kekunci alias
4. Pilihan: tambah `GOOGLE_WEB_CLIENT_ID` jika mahu Google Sign-In aktif (pastikan SHA-1 sijil **release** dari halaman **Summary** Actions turut didaftarkan dalam Google Cloud Console).
5. Push ke `main`, klik **Run workflow**, atau push tag `v3.0.0` untuk menerbitkan GitHub Release bersama APK bertandatangan secara automatik.

## Binaan Tempatan (Pilihan)
```bash
# Debug
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug

# Release bertandatangan (melalui pemboleh ubah persekitaran)
export RELEASE_KEYSTORE_PATH="/laluan/selamat/release.jks"
export RELEASE_KEYSTORE_PASSWORD="kata-laluan-keystore"
export RELEASE_KEY_ALIAS="networkanalysis"
export RELEASE_KEY_PASSWORD="kata-laluan-key"
gradle --no-daemon assembleRelease
```
Hasil APK release: `app/build/outputs/apk/release/app-release.apk`.
