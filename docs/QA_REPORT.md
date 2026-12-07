# RoomBill — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.roombill` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `roombill-release-upload.jks` (`alias: upload_key`, SHA-256 `E0:19:B5:9C:29:5D:85:96:B6:10:18:9F:17:97:B4:2A:84:8F:2C:8B:72:67:49:86:D5:79:CC:58:92:15:FE:37`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostRoomLogicTest`):** `5 / 5 PASSED` (electricity/water unit calculation, water minimum charge rule `100` THB floor, negative delta guard, monthly KPI summary, cross-year rollover `2026-12 -> 2027-01`, PromptPay EMVCo CRC-16, and OpenXML `.xlsx` ZIP binary output).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 3s (R8 minified + resource shrinking + Google Play Billing `8.0.0` `ProductType.SUBS` + ZXing `3.5.3` + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/roombill-release.aab`: 4,192,296 bytes (`jarsigner -verify` exit 0).
   - `release_out/roombill-release.apk`: 2,367,487 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`SM_G770F`, `adb-RF8N30L7JBE-qFTOoF._adb-tls-connect._tcp`):**
   - `adb install -r release_out/roombill-release.apk`: `Performing Streamed Install` -> `Success`.
   - `adb shell am start -n com.pmdeveloper.roombill/.MainActivity`: Started cleanly; `logcat` (`AndroidRuntime:E FATAL:E`) showed zero app crashes.
   - Note: Device was in dream/AOD display mode (`mShowingDream=true`), so interactive screen taps wait for screen wake/unlock.
4. **Visual Assets Inspection:** Inspected [icon_512.png](file:///C:/Users/pmand/Documents/Codex/roombill/playstore_assets/icon_512.png) and [screen_01_th.png](file:///C:/Users/pmand/Documents/Codex/roombill/playstore_assets/screen_01_th.png) — warm teal frosted 2.5D glass dorm card + golden key badge with zero text/digits, crisp Thai typography, 2.5D satin slab buttons.
