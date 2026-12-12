import { SAMPLE_CART, SAMPLE_PRODUCTS, type Product } from "./data";
import { type AppState, type Overlay, baseState, withBarcode } from "./state";
import { draftFrom, type Draft } from "./screens/Items";

export type PageId =
  | "barcode"
  | "onb"
  | "bill"
  | "prod"
  | "price"
  | "pay"
  | "rcpt"
  | "hist"
  | "sales"
  | "set"
  | "backup"
  | "empty";
export interface Preset {
  id: string;
  n?: number;
  /** Number in the barcode & branding update list (B01–B25). */
  b?: number;
  title: string;
  page: PageId;
  note?: string;
  make: () => AppState;
}

const st = (patch: Partial<AppState> = {}): AppState => ({ ...baseState(), ...patch });
const stack = (...o: (Overlay | string)[]) =>
  o.map((x) => (typeof x === "string" ? { type: x } : x));
const cart = { cart: SAMPLE_CART };
const draft = (patch: Partial<Draft>, base?: Product): Draft => ({ ...draftFrom(base), ...patch });
const chickenDraft = (patch: Partial<Draft> = {}) =>
  draft({
    id: "new-chicken",
    isNew: true,
    name: "Chicken",
    price: "160",
    unit: "kg",
    visual: { kind: "emoji", value: "🍗" },
    color: "peach",
    cats: ["meat"],
    ...patch,
  });
const checkout = (extra: Partial<AppState> = {}) =>
  st({ ...cart, stack: stack("cart", "checkout"), ...extra });
const upi = (extra: Partial<AppState> = {}) =>
  checkout({
    payMethod: "upi",
    customer: { name: "Anil Kumar", phone: "98470 12345", wa: "", sameWa: true },
    stack: stack("cart", "checkout", "upi"),
    ...extra,
  });
const newStore = {
  products: [],
  categories: [{ id: "all", name: "All" }],
  bills: [],
  store: { ...baseState().store, logo: null },
};

export const PRESETS: Preset[] = [
  // 03 Onboarding & branding
  {
    id: "splash",
    n: 1,
    b: 1,
    page: "onb",
    title: "Splash screen · URbill",
    note: "First launch: URbill by SNSR. Auto-advances in ~1.5 s.",
    make: () => st({ stack: stack("splash") }),
  },
  {
    id: "splash-personal",
    page: "onb",
    title: "Splash · after store setup",
    note: "Owner branding leads; “URbill by SNSR” stays as a quiet credit.",
    make: () =>
      st({
        store: {
          ...baseState().store,
          name: "Royal Supermarket",
          appName: "Royal Supermarket Bill",
          logo: { kind: "emoji", value: "🛒" },
        },
        stack: stack({ type: "splash", p: { personal: true } }),
      }),
  },
  {
    id: "welcome",
    n: 2,
    b: 2,
    page: "onb",
    title: "Welcome · URbill",
    note: "Two choices only. No login, no account.",
    make: () => st({ ...newStore, stack: stack("welcome") }),
  },
  {
    id: "setup",
    n: 3,
    page: "onb",
    title: "New store setup",
    note: "Only store name is required.",
    make: () => st({ ...newStore, stack: stack("welcome", "setup") }),
  },
  {
    id: "setup-logo",
    n: 4,
    page: "onb",
    title: "Store logo selection",
    note: "Camera, gallery, emoji or initials.",
    make: () => st({ ...newStore, stack: stack("welcome", "setup"), sheet: { type: "logoPick" } }),
  },
  {
    id: "branding",
    n: 5,
    page: "onb",
    title: "Custom application branding",
    note: "“Royal Supermarket” → suggests “Royal Supermarket Bill”. Owner overrides it; live preview updates.",
    make: () =>
      st({
        ...newStore,
        store: { ...baseState().store, logo: { kind: "emoji", value: "🛒" } },
        stack: stack("welcome", {
          type: "setup",
          p: { name: "Royal Supermarket", custom: true, appName: "Royal Bill", focus: "branding" },
        }),
      }),
  },
  {
    id: "restore",
    n: 6,
    page: "onb",
    title: "Restore existing store",
    note: "Local vs cloud clearly labelled. Password-protected files ask for a password.",
    make: () =>
      st({ ...newStore, stack: stack("welcome", { type: "restore", p: { selected: 0 } }) }),
  },

  // 04 Billing & categories
  {
    id: "billing-empty",
    n: 7,
    page: "bill",
    title: "Main billing — empty",
    note: "Fresh store: no products yet. CTA goes to Items → Add product.",
    make: () => st({ ...newStore, store: { ...baseState().store, name: "Royal Supermarket" } }),
  },
  {
    id: "billing",
    n: 8,
    page: "bill",
    title: "Main billing — populated",
    note: "Two-column pills, cart badges, floating bill bar above nav.",
    make: () => st(cart),
  },
  {
    id: "billing-cat",
    n: 9,
    page: "bill",
    title: "Main billing — custom category",
    note: "Meat is the default (star). Dashed Add Item tile ends custom categories only.",
    make: () => st({ activeCat: "meat", defaultCat: "meat", cart: SAMPLE_CART.slice(0, 1) }),
  },
  {
    id: "search",
    n: 10,
    page: "bill",
    title: "Product search",
    note: "Searches every product regardless of category.",
    make: () => st({ ...cart, searchOpen: true, search: "chi" }),
  },
  {
    id: "cat-create",
    n: 11,
    page: "bill",
    title: "Create category",
    make: () => st({ sheet: { type: "catCreate", p: { name: "Fruits" } } }),
  },
  {
    id: "cat-menu",
    n: 12,
    page: "bill",
    title: "Category long-press menu",
    note: "Long-press a custom category. Delete is separated from normal actions.",
    make: () => st({ activeCat: "meat", sheet: { type: "catMenu", p: { catId: "meat" } } }),
  },
  {
    id: "cat-rename",
    n: 13,
    page: "bill",
    title: "Rename category",
    make: () => st({ activeCat: "meat", sheet: { type: "catRename", p: { catId: "meat" } } }),
  },
  {
    id: "cat-reorder",
    n: 14,
    page: "bill",
    title: "Reorder categories",
    note: "All is pinned first and cannot move.",
    make: () => st({ defaultCat: "meat", sheet: { type: "catReorder" } }),
  },
  {
    id: "cat-delete",
    n: 15,
    page: "bill",
    title: "Delete category",
    note: "Products are never deleted with a category.",
    make: () => st({ activeCat: "veg", dialog: { type: "catDelete", p: { catId: "veg" } } }),
  },
  {
    id: "cat-add",
    n: 16,
    page: "bill",
    title: "Add products to category",
    note: "Search + multi-select with previews.",
    make: () =>
      st({
        activeCat: "drinks",
        sheet: {
          type: "catAddProducts",
          p: { catId: "drinks", preselect: ["milk", "cola", "tea", "water", "oil", "banana"] },
        },
      }),
  },
  {
    id: "cat-remove",
    n: 17,
    page: "bill",
    title: "Remove product from category",
    make: () =>
      st({
        activeCat: "meat",
        dialog: { type: "catRemove", p: { catId: "meat", productId: "chicken" } },
      }),
  },

  // 06 Pricing & cart
  {
    id: "qty",
    n: 18,
    page: "price",
    title: "Quick quantity selector",
    note: "Opens for weighted items. Quick weight pills, kg/g switch.",
    make: () => st({ sheet: { type: "qty", p: { productId: "chicken", qty: "1.5" } } }),
  },
  {
    id: "price-auto",
    n: 19,
    page: "price",
    title: "Custom price disabled",
    note: "2 kg × ₹160/kg, but the 2 kg offer rule applies (₹300).",
    make: () => st({ sheet: { type: "qty", p: { productId: "fish", qty: "2" } } }),
  },
  {
    id: "price-custom",
    n: 20,
    page: "price",
    title: "Custom price enabled",
    note: "Chicken 2 kg: calculated ₹320 → customer pays ₹240. Affects this sale only.",
    make: () =>
      st({
        sheet: {
          type: "qty",
          p: { productId: "chicken", qty: "2", custom: true, customPrice: "240" },
        },
      }),
  },
  {
    id: "rate-update",
    n: 21,
    page: "price",
    title: "Quick default rate update",
    note: "Edited rate reveals “Save as default rate”.",
    make: () =>
      st({
        sheet: {
          type: "qty",
          p: { productId: "chicken", qty: "1", editRate: true, rate: "180", save: true },
        },
      }),
  },
  {
    id: "cart-empty",
    n: 34,
    page: "price",
    title: "Empty cart",
    make: () => st({ stack: stack("cart") }),
  },
  {
    id: "cart",
    n: 35,
    page: "price",
    title: "Populated cart",
    note: "Custom-priced lines show the struck calculated price.",
    make: () => st({ ...cart, stack: stack("cart") }),
  },
  {
    id: "cart-edit",
    n: 36,
    page: "price",
    title: "Edit cart item",
    make: () =>
      st({
        ...cart,
        stack: stack("cart"),
        sheet: { type: "qty", p: { productId: "chicken", lineId: "c1" } },
      }),
  },
  {
    id: "discount",
    n: 39,
    page: "price",
    title: "Discount selection",
    make: () => checkout({ discount: { kind: "flat", value: 20 }, sheet: { type: "discount" } }),
  },

  // 05 Product management
  {
    id: "items",
    n: 22,
    page: "prod",
    title: "Items management",
    note: "Swatch = pill colour; chips = categories.",
    make: () => st({ tab: "items" }),
  },
  {
    id: "add",
    n: 23,
    page: "prod",
    title: "Add product",
    note: "Advanced options stay collapsed by default.",
    make: () =>
      st({
        tab: "items",
        stack: stack({
          type: "editor",
          p: {
            draft: draft({
              name: "Paneer",
              price: "90",
              unit: "packet",
              visual: { kind: "emoji", value: "🧀" },
              color: "yellow",
              cats: ["grocery"],
            }),
          },
        }),
      }),
  },
  {
    id: "edit",
    n: 24,
    page: "prod",
    title: "Edit product",
    make: () => st({ tab: "items", stack: stack({ type: "editor", p: { id: "tomato" } }) }),
  },
  {
    id: "advanced",
    n: 25,
    page: "prod",
    title: "Advanced pricing",
    note: "All pricing units incl. custom and open price.",
    make: () =>
      st({
        tab: "items",
        stack: stack({ type: "editor", p: { id: "chicken", focus: "advanced" } }),
      }),
  },
  {
    id: "rules",
    n: 26,
    page: "prod",
    title: "Quantity pricing rules",
    note: "1 kg = ₹160 · 2 kg = ₹300 · 5 kg = ₹720 with live preview.",
    make: () =>
      st({ tab: "items", stack: stack({ type: "editor", p: { id: "chicken", focus: "rules" } }) }),
  },
  {
    id: "custom-unit",
    n: 27,
    page: "prod",
    title: "Custom pricing unit",
    make: () =>
      st({
        tab: "items",
        stack: stack({
          type: "editor",
          p: {
            focus: "units",
            draft: draft({
              name: "Coriander Leaves",
              price: "10",
              unit: "custom",
              customUnit: "bundle",
              advanced: true,
              visual: { kind: "emoji", value: "🌿" },
              color: "mint",
            }),
          },
        }),
      }),
  },
  {
    id: "emoji",
    n: 28,
    page: "prod",
    title: "Emoji suggestions",
    note: "Typing “Chicken” instantly suggests 🍗 🐔 🍖 🥩, offline.",
    make: () =>
      st({
        tab: "items",
        stack: stack({ type: "editor", p: { focus: "emoji", draft: chickenDraft() } }),
      }),
  },
  {
    id: "online",
    n: 29,
    page: "prod",
    title: "Online image suggestions",
    note: "Photos and flat 2D art from a supported provider; Google Images only as manual search.",
    make: () =>
      st({
        tab: "items",
        stack: stack({
          type: "editor",
          p: {
            focus: "images",
            draft: chickenDraft({
              visual: { kind: "image", src: "/img/chicken.webp", style: "photo" },
            }),
          },
        }),
      }),
  },
  {
    id: "gallery",
    n: 30,
    page: "prod",
    title: "Gallery image selection",
    make: () =>
      st({
        tab: "items",
        stack: stack({ type: "editor", p: { draft: chickenDraft() } }, "gallery"),
      }),
  },
  {
    id: "crop",
    n: 31,
    page: "prod",
    title: "Image crop and preview",
    make: () =>
      st({
        tab: "items",
        stack: stack(
          { type: "editor", p: { draft: draft({ name: "Tomato", price: "40", unit: "kg" }) } },
          "gallery",
          { type: "crop", p: { src: "/img/tomato.webp" } },
        ),
      }),
  },
  {
    id: "color",
    n: 32,
    page: "prod",
    title: "Product pill colour selection",
    note: "Custom HEX fills the whole pill; text contrast is automatic.",
    make: () =>
      st({
        tab: "items",
        stack: stack({
          type: "editor",
          p: { focus: "color", draft: chickenDraft({ color: "#FFC9A8" }) },
        }),
      }),
  },
  {
    id: "delete-product",
    n: 33,
    page: "prod",
    title: "Delete product confirmation",
    note: "Historical bills are unaffected.",
    make: () => st({ tab: "items", dialog: { type: "productDelete", p: { id: "bread" } } }),
  },

  // 07 Checkout & payments
  { id: "checkout", n: 37, page: "pay", title: "Checkout", make: () => checkout() },
  {
    id: "customer",
    n: 38,
    page: "pay",
    title: "Customer information",
    note: "Everything is optional. “Skip” clears it.",
    make: () =>
      checkout({
        sheet: { type: "customer" },
        customer: { name: "Anil Kumar", phone: "98470 12345", wa: "", sameWa: true },
      }),
  },
  {
    id: "cash",
    n: 40,
    page: "pay",
    title: "Cash payment",
    note: "Amount received → change to return.",
    make: () => checkout({ cashReceived: "500" }),
  },
  {
    id: "upi-hidden",
    n: 41,
    page: "pay",
    title: "UPI payment with hidden QR",
    note: "QR hidden by default. Approve directly after the customer scans the shop QR.",
    make: () => upi(),
  },
  {
    id: "upi-qr",
    n: 42,
    page: "pay",
    title: "UPI payment with visible QR",
    note: "Illustrative demo QR. Real build encodes upi://pay?pa=…&am=482.",
    make: () => upi({ qrVisible: true }),
  },
  {
    id: "upi-confirm",
    n: 43,
    page: "pay",
    title: "Manual payment confirmation",
    note: "No automatic detection. Owner confirms receipt.",
    make: () => upi({ dialog: { type: "paymentConfirm", p: { method: "upi" } } }),
  },
  {
    id: "credit",
    n: 44,
    page: "pay",
    title: "Credit payment",
    note: "Credit = unpaid / outstanding.",
    make: () =>
      checkout({
        payMethod: "credit",
        customer: { name: "Fathima Stores", phone: "94461 77881", wa: "", sameWa: true },
      }),
  },
  {
    id: "complete",
    n: 45,
    page: "pay",
    title: "Completed bill",
    note: "Customer has WhatsApp → one-tap prefilled chat.",
    make: () => st({ stack: stack({ type: "complete", p: { no: "MS-1048" } }) }),
  },
  {
    id: "complete-unpaid",
    page: "pay",
    title: "Completed — unpaid credit",
    note: "No paid-success styling for credit.",
    make: () => st({ stack: stack({ type: "complete", p: { no: "MS-1046" } }) }),
  },

  // 08 Receipts
  {
    id: "r-digital",
    n: 46,
    page: "rcpt",
    title: "Digital receipt",
    make: () => st({ stack: stack({ type: "receipt", p: { no: "MS-1048", format: "digital" } }) }),
  },
  {
    id: "r-pdf",
    n: 47,
    page: "rcpt",
    title: "PDF receipt",
    make: () =>
      st({ taxOn: true, stack: stack({ type: "receipt", p: { no: "MS-1046", format: "pdf" } }) }),
  },
  {
    id: "r-58",
    n: 48,
    page: "rcpt",
    title: "Thermal receipt · 58 mm",
    note: "Ink-efficient: mono, no fills, custom price marked *.",
    make: () => st({ stack: stack({ type: "receipt", p: { no: "MS-1044", format: "58" } }) }),
  },
  {
    id: "r-80",
    page: "rcpt",
    title: "Thermal receipt · 80 mm",
    make: () => st({ stack: stack({ type: "receipt", p: { no: "MS-1048", format: "80" } }) }),
  },
  {
    id: "share",
    n: 49,
    page: "rcpt",
    title: "Share bill",
    note: "Android share menu with PDF / image / text.",
    make: () =>
      st({
        stack: stack({ type: "complete", p: { no: "MS-1048" } }),
        sheet: { type: "share", p: { no: "MS-1048", mode: "android" } },
      }),
  },
  {
    id: "share-wa",
    page: "rcpt",
    title: "Send via WhatsApp",
    note: "Prefilled text; owner taps send in WhatsApp.",
    make: () =>
      st({
        stack: stack({ type: "complete", p: { no: "MS-1048" } }),
        sheet: { type: "share", p: { no: "MS-1048", mode: "whatsapp" } },
      }),
  },

  // 09 History
  {
    id: "history",
    n: 50,
    b: 8,
    page: "hist",
    title: "Bill history · full-width search",
    note: "Barcode OFF: Statistics lives in the bottom nav.",
    make: () => st({ tab: "history" }),
  },
  {
    id: "hist-filter",
    n: 51,
    page: "hist",
    title: "History filters",
    make: () => st({ tab: "history", sheet: { type: "histFilter", p: { range: true } } }),
  },
  {
    id: "bill-detail",
    n: 52,
    page: "hist",
    title: "Historical bill details",
    make: () => st({ tab: "history", stack: stack({ type: "billDetail", p: { no: "MS-1048" } }) }),
  },
  {
    id: "bill-unpaid",
    page: "hist",
    title: "Unpaid bill · mark as paid",
    make: () => st({ tab: "history", stack: stack({ type: "billDetail", p: { no: "MS-1046" } }) }),
  },
  {
    id: "bill-refund",
    page: "hist",
    title: "Refund confirmation",
    make: () =>
      st({
        tab: "history",
        stack: stack({ type: "billDetail", p: { no: "MS-1047" } }),
        dialog: { type: "billVoid", p: { no: "MS-1047", kind: "refund" } },
      }),
  },
  {
    id: "bill-cancelled",
    page: "hist",
    title: "Cancelled bill (record kept)",
    make: () => st({ tab: "history", stack: stack({ type: "billDetail", p: { no: "MS-1040" } }) }),
  },

  // 10 Sales
  {
    id: "sales-month",
    n: 53,
    page: "sales",
    title: "Monthly sales dashboard",
    make: () => st({ tab: "sales", salesRange: "month" }),
  },
  {
    id: "sales-day",
    n: 54,
    page: "sales",
    title: "Daily sales dashboard",
    make: () => st({ tab: "sales", salesRange: "day" }),
  },
  {
    id: "sales-range",
    n: 55,
    page: "sales",
    title: "Sales report date selection",
    make: () => st({ tab: "sales", sheet: { type: "dateRange" } }),
  },
  {
    id: "sales-year",
    page: "sales",
    title: "Yearly view",
    make: () => st({ tab: "sales", salesRange: "year" }),
  },

  // 11 Settings
  {
    id: "settings",
    n: 56,
    page: "set",
    title: "Settings",
    make: () => st({ stack: stack("settings") }),
  },
  {
    id: "set-store",
    n: 57,
    page: "set",
    title: "Store information settings",
    make: () => st({ stack: stack("settings", "set-store") }),
  },
  {
    id: "set-appearance",
    n: 58,
    page: "set",
    title: "Appearance settings",
    make: () =>
      st({
        stack: stack("settings", "set-appearance"),
        store: {
          ...baseState().store,
          customAppName: true,
          appName: "Royal Bill",
          logo: { kind: "emoji", value: "🛒" },
        },
      }),
  },
  {
    id: "set-payments",
    n: 59,
    page: "set",
    title: "Payment settings",
    make: () => st({ stack: stack("settings", "set-payments") }),
  },
  {
    id: "set-bill",
    n: 60,
    page: "set",
    title: "Bill preferences",
    make: () => st({ taxOn: true, stack: stack("settings", "set-bill") }),
  },
  {
    id: "set-printer",
    n: 61,
    page: "set",
    title: "Printer settings",
    make: () => st({ stack: stack("settings", "set-printer") }),
  },
  {
    id: "set-language",
    page: "set",
    title: "Language",
    make: () => st({ language: "ml", stack: stack("settings", "set-language") }),
  },

  // 12 Backup & updates
  {
    id: "backup",
    n: 62,
    page: "backup",
    title: "Backup and restore",
    make: () => st({ stack: stack("settings", "set-backup") }),
  },
  {
    id: "backup-progress",
    page: "backup",
    title: "Backup progress",
    make: () =>
      st({ backup: "progress", backupProgress: 54, stack: stack("settings", "set-backup") }),
  },
  {
    id: "restore-confirm",
    page: "backup",
    title: "Restore confirmation",
    make: () =>
      st({
        stack: stack("settings", "set-backup"),
        dialog: { type: "restoreConfirm", p: { file: "MyStore_2025-12-08.urbill" } },
      }),
  },
  {
    id: "about",
    n: 63,
    b: 3,
    page: "backup",
    title: "About",
    note: "Store branding first; URbill by SNSR and developer credits always kept.",
    make: () =>
      st({
        stack: stack("settings", "about"),
        store: {
          ...baseState().store,
          appName: "Royal Supermarket Bill",
          logo: { kind: "emoji", value: "🛒" },
        },
      }),
  },
  {
    id: "update-check",
    n: 64,
    page: "backup",
    title: "Check for update",
    note: "Manual only.",
    make: () => st({ update: "checking", stack: stack("settings", "about", "update") }),
  },
  {
    id: "update-available",
    n: 65,
    page: "backup",
    title: "Update available",
    note: "Release notes + download size.",
    make: () => st({ update: "available", stack: stack("settings", "about", "update") }),
  },
  {
    id: "update-download",
    page: "backup",
    title: "Download confirmation",
    make: () =>
      st({
        update: "available",
        stack: stack("settings", "about", "update"),
        dialog: { type: "updateDownload" },
      }),
  },
  {
    id: "update-progress",
    page: "backup",
    title: "Download progress",
    make: () =>
      st({
        update: "downloading",
        updateProgress: 62,
        stack: stack("settings", "about", "update"),
      }),
  },
  {
    id: "update-install",
    page: "backup",
    title: "Installation confirmation",
    make: () =>
      st({
        update: "ready",
        stack: stack("settings", "about", "update"),
        dialog: { type: "updateInstall" },
      }),
  },
  {
    id: "update-latest",
    page: "backup",
    title: "Latest version installed",
    make: () => st({ update: "latest", stack: stack("settings", "about", "update") }),
  },

  // 14 Empty & error states
  { id: "e-noproducts", page: "empty", title: "No products", make: () => st({ ...newStore }) },
  {
    id: "e-nocats",
    page: "empty",
    title: "No categories",
    note: "Only All exists; the + pill creates one.",
    make: () =>
      st({
        categories: [{ id: "all", name: "All" }],
        products: SAMPLE_PRODUCTS.map((p) => ({ ...p, cats: [] })),
      }),
  },
  {
    id: "e-emptycat",
    page: "empty",
    title: "Empty category",
    make: () =>
      st({
        categories: [...baseState().categories, { id: "fruits", name: "Fruits" }],
        activeCat: "fruits",
      }),
  },
  {
    id: "e-emptycart",
    page: "empty",
    title: "Empty cart",
    make: () => st({ stack: stack("cart") }),
  },
  {
    id: "e-nobills",
    page: "empty",
    title: "No previous bills",
    make: () => st({ tab: "history", bills: [] }),
  },
  {
    id: "e-nosales",
    page: "empty",
    title: "No sales data",
    make: () => st({ tab: "sales", bills: [] }),
  },
  {
    id: "e-offline",
    page: "empty",
    title: "No internet · image suggestions",
    make: () =>
      st({
        online: false,
        tab: "items",
        stack: stack({ type: "editor", p: { focus: "images", draft: chickenDraft() } }),
      }),
  },
  {
    id: "e-imgfail",
    page: "empty",
    title: "Image suggestions unavailable",
    make: () =>
      st({
        imagesState: "unavailable",
        tab: "items",
        stack: stack({ type: "editor", p: { focus: "images", draft: chickenDraft() } }),
      }),
  },
  {
    id: "e-imgload",
    page: "empty",
    title: "Image suggestions loading",
    make: () =>
      st({
        imagesState: "loading",
        tab: "items",
        stack: stack({ type: "editor", p: { focus: "images", draft: chickenDraft() } }),
      }),
  },
  {
    id: "e-upi",
    page: "empty",
    title: "Invalid UPI ID",
    make: () => st({ stack: stack("settings", { type: "set-payments", p: { upi: "mystore@" } }) }),
  },
  {
    id: "e-qty",
    page: "empty",
    title: "Invalid quantity",
    make: () => st({ sheet: { type: "qty", p: { productId: "chicken", qty: "0" } } }),
  },
  {
    id: "e-price",
    page: "empty",
    title: "Invalid price",
    make: () =>
      st({
        tab: "items",
        stack: stack({
          type: "editor",
          p: { errors: true, draft: draft({ name: "Paneer", price: "" }) },
        }),
      }),
  },
  {
    id: "e-printer",
    page: "empty",
    title: "Printer disconnected",
    make: () =>
      st({
        printer: { connected: false, name: "RPP02N · 58 mm", paper: "58" },
        stack: stack({ type: "complete", p: { no: "MS-1048" } }),
        dialog: { type: "printerOff" },
      }),
  },
  {
    id: "e-backup",
    page: "empty",
    title: "Backup failed",
    make: () => st({ backup: "failed", stack: stack("settings", "set-backup") }),
  },
  {
    id: "e-backupfile",
    page: "empty",
    title: "Invalid backup file",
    make: () =>
      st({ ...newStore, stack: stack("welcome", { type: "restore", p: { error: true } }) }),
  },
  {
    id: "e-update",
    page: "empty",
    title: "Update unavailable · offline",
    make: () =>
      st({ online: false, update: "offline", stack: stack("settings", "about", "update") }),
  },
  {
    id: "e-updatefail",
    page: "empty",
    title: "Update failed",
    make: () => st({ update: "failed", stack: stack("settings", "about", "update") }),
  },
];

const BC = (s: AppState) => withBarcode(s);
const code = "8901058851298";
const scan = (extra: Partial<AppState> = {}, p: Record<string, unknown> = {}) =>
  BC(
    st({
      cart: SAMPLE_CART,
      camPerm: "granted",
      stack: stack({ type: "scanner", p: { mode: "bill", ...p } }),
      ...extra,
    }),
  );
const milkScan = { productId: "milk", code: "8901262010016", added: 1, inCart: 3, at: 1 };
const bcEditor = (p: Record<string, unknown>, extra: Partial<AppState> = {}) =>
  BC(
    st({ tab: "items", stack: stack({ type: "editor", p: { focus: "barcode", ...p } }), ...extra }),
  );

export const BARCODE_PRESETS: Preset[] = [
  {
    id: "settings-bc-off",
    b: 4,
    page: "set",
    title: "Barcode settings · OFF",
    note: "Default OFF. Sub-options hidden.",
    make: () => st({ stack: stack({ type: "settings", p: { focus: "barcode" } }) }),
  },
  {
    id: "settings-bc-on",
    b: 5,
    page: "set",
    title: "Barcode settings · ON",
    note: "Reveals continuous scanning, sound and vibration.",
    make: () => BC(st({ stack: stack({ type: "settings", p: { focus: "barcode" } }) })),
  },
  {
    id: "nav-off",
    b: 6,
    page: "bill",
    title: "Bottom navigation · barcode disabled",
    note: "4 evenly weighted destinations; Settings moved to the top-bar gear.",
    make: () => st({ tab: "items" }),
  },
  {
    id: "nav-on",
    b: 7,
    page: "bill",
    title: "Bottom navigation · barcode enabled",
    note: "Raised scanner at the exact viewport centre; equal left/right regions.",
    make: () => BC(st({ cart: SAMPLE_CART })),
  },
  {
    id: "history-stats",
    b: 9,
    page: "hist",
    title: "History · full-width search (barcode ON)",
    note: "Barcode ON: Statistics stays in the bottom navigation.",
    make: () => BC(st({ tab: "history" })),
  },
  {
    id: "stats-from-history",
    b: 10,
    page: "hist",
    title: "Statistics · barcode enabled",
    note: "Statistics stays available as a bottom navigation destination.",
    make: () => BC(st({ tab: "sales" })),
  },
  {
    id: "add-barcode",
    b: 11,
    page: "prod",
    title: "Add item · barcode section",
    make: () =>
      bcEditor({
        draft: draft({
          name: "Paneer 200 g",
          price: "90",
          unit: "packet",
          visual: { kind: "emoji", value: "🧀" },
          color: "yellow",
          barcodes: [code],
        }),
      }),
  },
  {
    id: "edit-barcode",
    b: 12,
    page: "prod",
    title: "Edit item · existing barcode",
    make: () => bcEditor({ id: "milk" }),
  },
  {
    id: "multi-barcode",
    b: 13,
    page: "prod",
    title: "Multiple barcode management",
    note: "Leading zeroes preserved (strings, not numbers).",
    make: () =>
      bcEditor({
        draft: draft(
          { barcodes: ["0890123456782", "0890123456799", ""] },
          SAMPLE_PRODUCTS.find((p) => p.id === "oil"),
        ),
      }),
  },
  {
    id: "scan-perm",
    b: 14,
    page: "barcode",
    title: "Barcode camera permission",
    note: "Asked only when a scanner opens, never at startup.",
    make: () => scan({ camPerm: "unknown" }),
  },
  {
    id: "scanner",
    b: 15,
    page: "barcode",
    title: "Barcode scanner",
    note: "Simulated preview. Native: CameraX + ML Kit.",
    make: () => scan(),
  },
  {
    id: "scan-success",
    b: 16,
    page: "barcode",
    title: "Successful barcode scan",
    note: "“Milk added — ₹28.00”. Same code in frame is ignored for 1.5 s.",
    make: () =>
      scan(
        {
          lastScan: milkScan,
          barcode: { ...baseState().barcode, enabled: true, continuous: false },
        },
        { success: true },
      ),
  },
  {
    id: "scan-continuous",
    b: 17,
    page: "barcode",
    title: "Continuous barcode scanning",
    make: () =>
      scan({
        cart: [...SAMPLE_CART, { ...SAMPLE_CART[4], id: "c6", qty: 2 }],
        lastScan: { productId: "bread", code: "8904004400113", added: 1, inCart: 3, at: 2 },
      }),
  },
  {
    id: "scan-unknown",
    b: 18,
    page: "barcode",
    title: "Unknown barcode",
    make: () => scan({ sheet: { type: "scanUnknown", p: { code } } }),
  },
  {
    id: "scan-link",
    b: 19,
    page: "barcode",
    title: "Link barcode to existing item",
    make: () => scan({ sheet: { type: "scanLink", p: { code, selected: "rusk" } } }),
  },
  {
    id: "scan-create",
    b: 20,
    page: "barcode",
    title: "Create product from scanned barcode",
    note: "Barcode prefilled; optionally add to bill after saving.",
    make: () =>
      BC(
        st({
          cart: SAMPLE_CART,
          camPerm: "granted",
          stack: stack(
            { type: "scanner", p: { mode: "bill" } },
            {
              type: "editor",
              p: {
                fromScan: code,
                focus: "barcode",
                draft: draft({
                  name: "Paneer 200 g",
                  price: "90",
                  unit: "packet",
                  visual: { kind: "emoji", value: "🧀" },
                  color: "yellow",
                  barcodes: [code],
                }),
              },
            },
          ),
        }),
      ),
  },
  {
    id: "scan-dup",
    b: 21,
    page: "barcode",
    title: "Duplicate barcode warning",
    note: "Never silently shared; owner resolves before saving.",
    make: () =>
      bcEditor(
        {
          draft: draft({
            name: "Toned Milk 500 ml",
            price: "26",
            visual: { kind: "emoji", value: "🥛" },
            color: "blue",
            barcodes: ["8901262010016"],
          }),
        },
        { dialog: { type: "dupBarcode", p: { code: "8901262010016", other: "Milk" } } },
      ),
  },
  {
    id: "scan-manual",
    b: 22,
    page: "barcode",
    title: "Manual barcode entry",
    make: () => scan({ lastScan: milkScan }, { manual: "0890123456782" }),
  },
  {
    id: "scan-weighted",
    b: 23,
    page: "barcode",
    title: "Weighted product scanned",
    note: "Opens the existing quantity & Custom Price sheet.",
    make: () =>
      scan({
        sheet: { type: "qty", p: { productId: "chicken", qty: "1.5", fromScan: "2100160000004" } },
      }),
  },
  {
    id: "scan-denied",
    b: 24,
    page: "barcode",
    title: "Camera permission denied",
    note: "Manual entry keeps billing moving.",
    make: () => scan({ camPerm: "denied" }),
  },
  {
    id: "scan-error",
    b: 25,
    page: "barcode",
    title: "Scanner unavailable / camera error",
    make: () => scan({ camError: true }),
  },
];
PRESETS.push(...BARCODE_PRESETS);

export const DARK_IDS = [
  "nav-on",
  "history-stats",
  "scanner",
  "scan-success",
  "settings-bc-on",
  "scan-unknown",
  "billing",
  "billing-cat",
  "price-custom",
  "cart",
  "checkout",
  "upi-qr",
  "complete",
  "online",
  "history",
  "sales-month",
  "settings",
  "cat-menu",
];
export const presetById = (id: string) => PRESETS.find((p) => p.id === id)!;
