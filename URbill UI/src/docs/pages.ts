import type { PageId } from "../proto/presets";

export const PAGES: { n: string; title: string; gallery?: PageId; sub?: string }[] = [
  { n: "00", title: "Project Overview" },
  {
    n: "01",
    title: "Design Foundations",
    sub: "Tokens for colour, type, spacing, radius, elevation, motion and icons. Proposed palette refined: primary-soft added for capsules, pastels paired with dark-theme tones.",
  },
  {
    n: "02",
    title: "Components & Variants",
    sub: "Every component shown in light and dark. In Compose these map to stateless composables with parameters matching the Figma component properties.",
  },
  {
    n: "03",
    title: "Onboarding & Branding",
    gallery: "onb",
    sub: "URbill by SNSR on first launch. No registration, login or Google account. Once a store is set up, its name, logo and optional app name lead everywhere except About.",
  },
  {
    n: "04",
    title: "Billing & Categories",
    gallery: "bill",
    sub: "The most important screen. The floating pill app bar holds the store logo, name, a Settings gear and the overflow menu. Below it: search, scrollable category pills, the two-column product grid and the floating bill bar. The bottom navigation changes with Barcode Billing (B06, B07).",
  },
  {
    n: "04B",
    title: "Barcode Billing",
    gallery: "barcode",
    sub: "Optional mode, OFF by default. Scanner states, scanning outcomes and recovery. The camera is simulated in this prototype; the native build uses CameraX + ML Kit Barcode Scanning. States B01–B13 live on their own pages (Onboarding, Billing, History, Product, Settings, About), each marked with a blue B tag.",
  },
  {
    n: "05",
    title: "Product Management",
    gallery: "prod",
    sub: "Items tab, the add/edit form with offline emoji suggestions, online image suggestions, gallery/crop, the pill colour picker and advanced pricing.",
  },
  {
    n: "06",
    title: "Pricing & Cart",
    gallery: "price",
    sub: "Quick quantity sheet with the Custom Price toggle directly below the quantity controls. Price changes affect only that sale unless “Save as default rate” is ticked.",
  },
  {
    n: "07",
    title: "Checkout & Payments",
    gallery: "pay",
    sub: "Optional customer details, Cash with change, UPI with QR hidden by default and manual approval, and Credit saved as unpaid.",
  },
  {
    n: "08",
    title: "Receipts & Sharing",
    gallery: "rcpt",
    sub: "Digital, PDF, 58 mm and 80 mm receipts. WhatsApp opens a prefilled chat; the owner sends it. PDF and image go through the Android share menu.",
  },
  {
    n: "09",
    title: "History",
    gallery: "hist",
    sub: "Searchable, filterable bill history. Cancellations and refunds change status but never delete the record. Search stays full width in both barcode modes; Statistics remains in the bottom navigation.",
  },
  {
    n: "10",
    title: "Sales Analytics · Statistics",
    gallery: "sales",
    sub: "Labelled “Statistics” in the app. A simple mobile dashboard in Indian number format (₹1,24,560), with daily, weekly, monthly, yearly and custom ranges.",
  },
  {
    n: "11",
    title: "Settings & Personalization",
    gallery: "set",
    sub: "Opened from the gear in the Billing top bar (no longer a bottom-nav tab); Back returns to where it was opened. Groups: billing, Barcode Billing, store & look, data, about.",
  },
  {
    n: "12",
    title: "Backup & Updates",
    gallery: "backup",
    sub: "Local and Google Drive backups (via the Android file picker), restore warnings, and update checks that run only when the owner taps the button.",
  },
  {
    n: "13",
    title: "Dark Mode",
    sub: "Key screens in dark theme. Pastel pills swap to deep tones of the same hue; QR and receipts stay on white paper.",
  },
  {
    n: "14",
    title: "Empty & Error States",
    gallery: "empty",
    sub: "Friendly, compact states that never block billing.",
  },
  {
    n: "15",
    title: "Interactive Prototype",
    sub: "All screens are wired together. Pick a workflow, or jump to any screen and keep tapping.",
  },
  {
    n: "16",
    title: "Developer Handoff",
    sub: "Rules, state machines, responsive behaviour and Compose mapping for the important interactions.",
  },
];
