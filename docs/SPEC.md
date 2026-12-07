# RoomBill — Technical & Product Specification (`docs/SPEC.md`)

- **App ID:** `roombill` (`com.pmdeveloper.roombill`)
- **Product Name:** RoomBill: Dorm & Rent Meter / RoomBill: จดมิเตอร์ & บิลหอพัก
- **Category:** Offline B2B Micro-SaaS for Dormitory, Apartment, Condos, and Rental House Landlords (Thailand / SEA / Global).
- **Zero-Server Monetization:**
  - **Subscription-First (B2B Unit Gate):** SKU `roombill_pro_sub` (`ProductType.SUBS`, base plans `monthly` **฿99/mo** [`$3.99`] & `yearly` **฿590/yr** [`$19.99`]). Free tier manages up to **5 rooms**; 6th+ rooms and unlimited Excel exports unlock with Pro.
  - **AdMob Rewarded + UMP:** Free users can optionally watch 1 Rewarded Ad (`RoomBill Rewarded`) for 24h `.xlsx` accounting ledger export. **Zero Banners / Zero Interstitials** to protect B2B landlord trust.
- **Core Features:**
  1. **Walk Mode Meter Reader:** Rapid sequential room-by-room electricity & water meter entry (`Save & Next Room`) designed for dark corridors and basements (100% offline).
  2. **Smart Utility Math:** Computes `(curr - prev) * rate`, applies configurable **Water Minimum Charge** (`waterMinCharge`, e.g., ฿100 minimum when unit usage is low), common area fee, and extra fees safely without negative deltas.
  3. **1-Tap LINE Invoice PNG + PromptPay EMVCo QR:** Generates crisp `1080px` itemized invoice cards with dynamic amount PromptPay QR (`CRC-16/CCITT-FALSE`), plus month rollover (`curr -> prev`, resets `paid=false`).
  4. **Pure-Java `.xlsx` Ledger Export:** Exports monthly rent + utility revenue summary for tax/accounting.
- **Target Compliance:** `compileSdk 34`, `targetSdk 36`, `minSdk 26`, R8 minified + shrunk, bilingual EN/TH.
