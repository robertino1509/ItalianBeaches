# Spiagge Italia

![Spiagge Italia](store_assets/en/feature_graphic_en_1024x500.png)

**Spiagge Italia** is a free, ad-free, open-source Android app for discovering and tracking Italian beaches — with a full offline catalog, live weather and sea conditions, interactive maps, and a personal **Sea Diary**.

---

## Key Features

- **Offline Beach Catalog:** Over 1,291 Italian beaches across coastal regions with local HD thumbnails, descriptions, GPS coordinates, sea basins, surface types, management info, and on-site services — all available offline.
- **Interactive Map:** Powered by MapLibre Native & OpenStreetMap with marker clustering, region quick-jump chips, *Favorites only* and *Visited only* filters, distance sorting, and one-tap navigation.
- **Live Weather & Sea Conditions:** Real-time air temperature, wind, wave height, sea surface temperature, and sea state via Open-Meteo, plus *Recommend today* (top 3 nearby beaches scored by live conditions) and *Sunny* / *Calm sea* filters.
- **Sea Diary & Favorites:**
  - Three sub-tabs: **Favorites**, **Visited**, and **Added by you**.
  - **1-tap Visited toggle** on beach cards, map previews, and detail toolbar — silently records the visit date (editable or clearable anytime via DatePicker).
  - **Per-region & national progress:** Regional progress badges and bars in Regions, a dedicated *Regional Diary* card, overall *Sea Diary* statistics with explored seas (`N/6`), clickable region filters, grouping *By region* or *By year*, and text summary sharing.
- **Custom Places & Personal Photos:** Add your own beaches and coastal spots with map tap + automatic place lookup, attach camera or gallery photos offline, and set any personal or Wikimedia photo as a custom cover (or restore the default local HD cover).
- **Backup & Restore:** Export and restore favorites, ratings, notes, visited flags/dates, custom covers, and user-added places via **Lite Backup (JSON)** or **Full Backup (ZIP including all personal photos)** with automatic format detection.
- **5 Languages:** Localized in **Italian**, **English**, **German**, **Spanish**, and **French**.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (adaptive portrait & landscape layouts)
- **Local Storage:** Room (`v16` with incremental migrations) + pre-packaged SQLite database
- **Async & Architecture:** Kotlin Coroutines, StateFlow, ViewModel, Navigation Compose
- **Maps & Networking:** MapLibre Android SDK, OkHttp, Kotlinx Serialization, Coil

---

## Building & Testing

**Requirements:**
- Android Studio (or Android SDK with `compileSdk = 35`, `targetSdk = 36`, `minSdk = 24`)
- JDK 17+

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

---

## Open Data & Attribution

- **Maps:** [MapLibre Native](https://maplibre.org/) & [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors
- **Weather & Marine Data:** [Open-Meteo](https://open-meteo.com/)
- **Encyclopedic Notes:** [Wikipedia](https://www.wikipedia.org/) (CC BY-SA 4.0)
- **Photos:** [Wikimedia Commons](https://commons.wikimedia.org/) & [Openverse](https://openverse.org/) (CC0 / CC BY / CC BY-SA)

---

## Privacy Policy

This app does not collect or sell personal data. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for full details.

---

## Support the Project

If you find **Spiagge Italia** useful, you can support its ongoing development with a voluntary donation:

- [Donate with PayPal](https://www.paypal.com/donate/?business=robi.aiello%40gmail.com&currency_code=EUR&item_name=Support+Spiagge+Italia+App)
- [Support on GoFundMe](https://gofund.me/bb5040948)

---

## License

Developed by **Roberto Aiello** (`robi.aiello@gmail.com`).  
Released under the [MIT License](LICENSE).
