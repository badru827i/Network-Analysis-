# Network Analysis — Android UI/UX 3.0

Aplikasi Android diagnostik rangkaian moden berasaskan **Kotlin + Jetpack Compose + Material 3** dengan reka bentuk **Glassmorphism UI/UX 3.0** (tema Gelap & Cerah, aksen Indigo, Electric Blue, dan Purple), dilengkapi templat aliran kerja **GitHub Actions CI/CD** untuk ujian automatik, semakan lint, dan binaan fail APK.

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
├── .github/workflows/android-ci.yml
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
1. Buka tab **Actions** dalam repositori ini.
2. Pilih workflow **Android CI/CD — Test & Build APK**.
3. Klik run terkini yang berjaya (**hijau**).
4. Di bahagian **Artifacts**, muat turun **`network-analysis-v3-debug-apk`**.
5. Laporan ujian unit & lint boleh dimuat turun daripada **`test-and-lint-reports`**, dan cap jari SHA-1 / SHA-256 APK dipaparkan dalam ringkasan (**Summary**) run tersebut.

## Mengaktifkan Google Sign-In Sebenar (Pilihan)
1. Buka **Settings → Secrets and variables → Actions** dalam repositori GitHub ini.
2. Tambah secret baharu bernama `GOOGLE_WEB_CLIENT_ID` dengan Web Client ID OAuth 2.0 anda daripada Google Cloud Console.
3. Jalankan semula workflow **Android CI/CD** melalui butang **Run workflow**.

## Binaan Tempatan (Pilihan)
```bash
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug
```
Hasil APK debug: `app/build/outputs/apk/debug/app-debug.apk`.
