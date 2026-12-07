# RoomBill — UI/UX & Theme Specification (`docs/UI_SPEC.md`)

- **Archetype:** Warm Teal & Champagne Amber **2.5D Satin Slab Frosted Liquid Glass** (KAIZEN-008, KAIZEN-009, KAIZEN-018, KAIZEN-019, KAIZEN-020).
- **Reference Inspiration:** Dribbble Fintech/Real-Estate Mobile UI (`https://dribbble.com/tags/mobile-ui-design`), Figma Glassmorphism (`https://www.figma.com/community/file/916292964643369242/glassmorphism-is-on-figma`).
- **Color Tokens:**
  - **Light (Ceramic Frosted):** Surface `#EEF7F6`, Frosted Card `rgba(255,255,255,0.84)`, Soft Rim `#FFFFFF`, Ink `#0E2220`, Muted `#56706C`.
  - **Dark (Carbon Frosted):** Surface `#081110`, Frosted Card `rgba(17,31,30,0.86)`, Soft Rim `rgba(255,255,255,0.14)`, Ink `#EFFAF8`, Muted `#8EA8A4`.
  - **Accents:** Satin Deep Teal (`#0D9488` -> `#0F766E`, Bevel `#09524C`), Champagne Gold (`#D97706`), Paid Emerald (`#10B981`), Pending Amber (`#F59E0B`).
- **Compact Chrome:**
  - Zero emojis on buttons/cards/tabs — crisp 24dp monochrome VectorDrawables (`ic_menu`, `ic_plus`, `ic_edit`, `ic_qr`, `ic_share`, `ic_download`, `ic_crown`, `ic_check`, `ic_settings`).
  - Top bar with `ic_app_logo_3d`, Pro/Room-Quota pill, and 3-line Menu (`ic_menu`) for Language (`EN/TH`), Theme, Utility Rates & PromptPay Settings, Month Rollover, Export `.xlsx`, Pro Subscription, and Restore Purchase.
  - Hero `CollectionArcView` donut progress ring showing collected vs pending monthly revenue cleanly at a glance.
