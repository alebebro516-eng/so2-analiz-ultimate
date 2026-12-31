# SO2 Analiz ULTIMATE — Android alpha

Offline-first Standoff 2 skin market analysis. Not affiliated with Axlebolt.

## Features
- Screenshot chart OCR and lot/request comparison.
- EMA-based trend analysis, volatility, drawdown, risk score, break-even calculation and scenario forecast.
- Local CSV price-history import and local portfolio/watchlist.

## Data safety
No game login, password, session token, automated buying/selling, scraping or undocumented API. The current build uses screenshots, manual inputs and local CSV only. No live market feed is implemented. Do not commit signing keys or secrets.

## Build
Requires JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Gradle 8.7. Run `./build-local.sh`. The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs unit tests and assembles a debug APK on pushes to main/master. Download artifact `so2-analiz-ultimate-debug-apk` from the workflow run.

Forecasts and risk/confidence values are heuristic scenario indicators, not calibrated probabilities or guarantees. CSV observations are not necessarily daily.

<!-- OCR integration diagnostics enabled in the Android build workflow. -->

<!-- Capture legacy screenshot workflow for UI reintegration. -->
