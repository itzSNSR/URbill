import { useMemo, type ReactNode } from "react";
import PhoneApp from "../proto/PhoneApp";
import { presetById } from "../proto/presets";
import { Spec } from "./Stage";

function Rules({ items }: { items: ReactNode[] }) {
  return (
    <ul className="space-y-2">
      {items.map((t, i) => (
        <li key={i} className="flex gap-3 text-[13.5px] leading-relaxed text-[#3c443b]">
          <span className="mt-[7px] h-1.5 w-1.5 shrink-0 rounded-full bg-[#246B50]" />
          <span>{t}</span>
        </li>
      ))}
    </ul>
  );
}

function Table({ head, rows }: { head: string[]; rows: ReactNode[][] }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[640px] text-left text-[13px]">
        <thead>
          <tr className="border-b-2 border-[#202420]">
            {head.map((h) => (
              <th key={h} className="py-2 pr-4 font-semibold">
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-black/[0.06]">
          {rows.map((r, i) => (
            <tr key={i}>
              {r.map((c, j) => (
                <td key={j} className="py-2.5 pr-4 align-top text-[#3c443b]">
                  {c}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const code = (t: string) => (
  <code className="rounded bg-[#eff2ec] px-1.5 py-0.5 font-mono text-[12px] text-[#0d3b29]">
    {t}
  </code>
);

function Sized({ w, h, label, scale }: { w: number; h: number; label: string; scale: number }) {
  const initial = useMemo(() => presetById("billing").make(), []);
  return (
    <figure>
      <PhoneApp initial={initial} width={w} height={h} scale={scale} interactive={false} />
      <figcaption className="mt-2 font-mono text-[11.5px] font-semibold text-[#555d54]">
        {label} · {w}×{h} dp
      </figcaption>
    </figure>
  );
}

const KOTLIN = `object BillTokens {
    val Primary        = Color(0xFF246B50)   // dark: 0xFF8BD5B0
    val PrimarySoft    = Color(0xFFD4EAD9)   // dark: 0xFF1D4C39
    val Background     = Color(0xFFF7F8F5)   // dark: 0xFF101310
    val Surface        = Color(0xFFFFFFFF)   // dark: 0xFF1A1E1A
    val Ink            = Color(0xFF202420)   // dark: 0xFFE6EAE3

    enum class Pastel(val light: Long, val dark: Long) {
        Mint(0xFFE0EDC9, 0xFF2B3A22), Blue(0xFFD6E8FF, 0xFF1F3149),
        Lavender(0xFFE6DFFF, 0xFF2D2846), Coral(0xFFFFDAD6, 0xFF47231F),
        Peach(0xFFFFE4BF, 0xFF45321A), Yellow(0xFFFFF0C2, 0xFF403816),
        Pink(0xFFFFD8E4, 0xFF452130), Neutral(0xFFFFFFFF, 0xFF232823)
    }

    val PillShape   = RoundedCornerShape(percent = 50)
    val SheetShape  = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val CardShape   = RoundedCornerShape(24.dp)
    val FieldShape  = RoundedCornerShape(18.dp)
    val Touch       = 48.dp
}

fun onPillColor(bg: Color) = if (bg.luminance() > 0.33f) BillTokens.Ink else Color.White`;

export default function Handoff() {
  return (
    <div className="space-y-6">
      <Spec title="Category rules" sub="These apply to the billing screen and the category sheets.">
        <Rules
          items={[
            <>
              {code("All")} is a system category. It always lists every product, cannot be renamed,
              moved or deleted, and is the initial default.
            </>,
            <>
              The {code("+")} pill creates unlimited custom categories. Long-press a custom category
              for Rename / Set as default / Reorder / Add items / Delete. Long-press All for Set as
              default only.
            </>,
            <>
              Exactly one default category is stored ({code("defaultCategoryId")}). It is selected
              on cold start and marked with a small star. Deleting the default category falls back
              to All.
            </>,
            <>
              Products and categories are many-to-many ({code("ProductCategoryCrossRef")}). Deleting
              a category deletes only its cross-refs. Removing a product from a category never
              deletes the product.
            </>,
            <>
              A dashed {code("Add Item")} tile ends every custom category grid (never All). It opens
              a searchable multi-select of existing products. New products are only created from
              Items.
            </>,
            <>
              A product's visual and pill colour are product-level, so the pill looks identical in
              All and every category.
            </>,
          ]}
        />
      </Spec>

      <Spec
        title="Pricing states · quick quantity sheet"
        sub="Line total = customPrice ?: (exact quantity rule ?: qty × rate). The rate and custom price are stored on the cart line, not the product."
      >
        <Table
          head={["State", "Trigger", "UI", "Line total", "Persists to product?"]}
          rows={[
            ["Auto", "Default", "Summary: “2 kg × ₹160/kg”", "qty × rate", "No"],
            [
              "Auto + offer",
              "qty equals a rule qty",
              "Amber “Offer applied” chip",
              "rule.price (e.g. 2 kg = ₹300)",
              "No",
            ],
            [
              "Custom price",
              "Custom Price toggle ON",
              "Big ₹ field, struck calculated total, “₹80 off (25%)”",
              "customPrice",
              "No",
            ],
            [
              "Rate edited",
              "“Edit rate” → new rate",
              "“Save as default rate” checkbox appears (off by default)",
              "qty × editedRate",
              "Only if ticked",
            ],
            [
              "Invalid",
              "qty ≤ 0, empty, or non-integer for pcs; price ≤ 0",
              "Red field + message; Add disabled",
              "—",
              "—",
            ],
          ]}
        />
        <div className="mt-4">
          <Rules
            items={[
              "Fixed units (piece, dozen, pair, packet, box) add in one tap. Weighted units (kg, g, mg, L, ml, m, cm, ft) and open price open the sheet. Long-press always opens it.",
              "The Custom Price toggle sits directly below the quantity controls. Turning it on focuses the field and opens the decimal keyboard; the footer action stays above the keyboard via imePadding().",
              "Editing a cart line reopens the same sheet with the line state and adds a Remove action.",
            ]}
          />
        </div>
      </Spec>

      <Spec
        title="Payments & bill status"
        sub="The app never verifies transactions. Status is always set by the owner."
      >
        <Table
          head={["Method", "Flow", "Resulting status", "Notes"]}
          rows={[
            [
              "Cash",
              "Checkout → (amount received → change) → Confirm",
              "paid",
              "Amount received is optional; a short amount blocks confirmation",
            ],
            [
              "UPI",
              "Checkout → UPI screen → Approve → “Payment received?” dialog",
              "paid",
              <>
                QR hidden by default; Show QR encodes {code("upi://pay?pa=&pn=&am=&cu=INR&tn=")}.
                Optional reference
              </>,
            ],
            [
              "Credit",
              "Checkout → Save as unpaid",
              "unpaid",
              "Adds to outstanding credit. Later: History → Mark paid (Cash / UPI)",
            ],
            [
              "Correction",
              "Bill detail → Cancel / Refund (+ reason)",
              "cancelled / refunded",
              "Record kept, excluded from totals, shown struck-through",
            ],
          ]}
        />
      </Spec>

      <Spec title="Toggle & disclosure behaviour">
        <Table
          head={["Control", "Default", "When ON"]}
          rows={[
            [
              "Custom Price (qty sheet)",
              "OFF",
              "Reveals final price field; summary label becomes “Customer pays”",
            ],
            [
              "Advanced pricing (product form)",
              "OFF (ON when product already uses rules or non-basic units)",
              "Reveals full unit list, custom unit, open price, quantity rules, purchase price, MRP, preview",
            ],
            [
              "Customize app name (setup / appearance)",
              "OFF → auto “{Store} Bill”",
              "Free-text name; preview updates live",
            ],
            [
              "Show QR (UPI)",
              "Hidden",
              "White QR card with store, UPI ID and amount; Hide QR returns",
            ],
            ["Use phone for WhatsApp", "ON", "OFF reveals a separate WhatsApp number field"],
            [
              "Taxes (bill preferences)",
              "OFF",
              "Rate chips; GST line shown on checkout and receipts",
            ],
            [
              "Password-protect backups",
              "OFF",
              "Password field with “cannot be recovered” warning",
            ],
          ]}
        />
      </Spec>

      <Spec
        title="Responsive layouts"
        sub="The grid stays 2 columns on phones (pills stretch). At ≥ 560 dp content width (foldables, small tablets) it becomes 3 columns. Bars keep fixed insets; sheets cap at 90% height (88% for tall lists)."
      >
        <div className="flex flex-wrap items-end gap-6">
          <Sized w={360} h={780} label="Compact phone" scale={0.5} />
          <Sized w={393} h={852} label="Reference" scale={0.5} />
          <Sized w={412} h={915} label="Large phone" scale={0.5} />
          <Sized w={600} h={900} label="Foldable inner" scale={0.5} />
        </div>
        <div className="mt-5">
          <Rules
            items={[
              <>
                Edge-to-edge: {code("enableEdgeToEdge()")}. The top bar pads{" "}
                {code("WindowInsets.statusBars")}, the bottom nav pads{" "}
                {code("WindowInsets.navigationBars")}, and the bill bar is offset by nav height + 8
                dp.
              </>,
              <>
                The product grid uses {code("LazyVerticalGrid(GridCells.Adaptive(168.dp))")} with
                bottom contentPadding = bill bar + nav + 16 dp, so the last row is never covered.
              </>,
              "Sheets use ModalBottomSheet with a sticky footer; the footer and focused field use imePadding() so the keyboard never hides the action.",
              "Predictive back: dialog → sheet → search → stack → Billing tab. Back on Billing with items in the cart keeps the cart.",
            ]}
          />
        </div>
      </Spec>

      <Spec
        title="Branding rules · URbill by SNSR"
        sub="The official product identity is URbill. Use this exact capitalisation everywhere."
      >
        <Rules
          items={[
            <>
              First launch (splash, welcome, launcher label, Android permission prompts) shows{" "}
              <b>URbill</b>, with “URbill by SNSR” as the credit line.
            </>,
            "After setup, the store's name, logo and optional custom app name are the primary branding on the billing bar, splash, shortcut and receipts.",
            "Receipts (digital, PDF, thermal) show only store information, never URbill branding.",
            <>
              About always shows URbill by SNSR, Sabarinadh S R and{" "}
              {code("https://github.com/itzSNSR")}, whatever the store customisation.
            </>,
            "Keep the current placeholder mark until the final URbill logo is supplied.",
          ]}
        />
      </Spec>

      <Spec
        title="Barcode Billing & dynamic navigation"
        sub="An optional mode, OFF by default, stored in DataStore (barcode_enabled, barcode_continuous, barcode_sound, barcode_vibrate). In the prototype these settings last only for the current session. Normal tap-to-bill always keeps working."
      >
        <Table
          head={["Area", "Barcode OFF", "Barcode ON"]}
          rows={[
            [
              "Bottom navigation",
              "Billing · Items · History · Statistics (4, evenly weighted)",
              "Billing · Items | ◉ Scanner | History · Statistics. Equal-width side regions keep the scanner at the true viewport centre",
            ],
            [
              "Statistics",
              "Bottom-nav destination (right end)",
              "Bottom-nav destination (right end); History search stays full width",
            ],
            [
              "Settings",
              "Gear in the Billing top bar → pushed route; Back returns to the previous screen",
              "Same",
            ],
            [
              "Item form",
              "Barcode section hidden (values kept)",
              "Barcode section: multiple codes, scan or type, duplicate resolution",
            ],
            [
              "Overlap",
              "Bill bar 96 dp above bottom",
              "Bill bar, FAB and snackbar +22 dp to clear the raised scanner",
            ],
          ]}
        />
        <div className="mt-5">
          <Table
            head={["Scan result", "Behaviour"]}
            rows={[
              [
                "Known fixed-price",
                "Add qty 1 (re-scan increments). Card: visual, “Milk added”, +1 · ₹28.00, In bill ×n. Optional beep + 18 ms haptic",
              ],
              [
                "Same code still in frame",
                "Ignored for 1.5 s (per-code cooldown); hint asks the owner to move it away",
              ],
              [
                "Weighted",
                <>
                  Opens {code("QuantityPriceSheet")} (weights, units, Custom Price). After Add: stay
                  in scanner if continuous, else return to Billing
                </>,
              ],
              [
                "Unknown",
                "Sheet: Product not found + code → Create new item (code prefilled, “Add to current bill” checked) · Link to existing item (searchable picker) · Scan again · Cancel",
              ],
              [
                "Manual entry",
                "Same pipeline as camera; available on the scanner, permission-denied and camera-error screens",
              ],
              ["Continuous OFF", "One successful scan closes the scanner and shows a snackbar"],
            ]}
          />
        </div>
        <div className="mt-5">
          <Rules
            items={[
              <>
                Barcodes are {code("String")} values (leading zeroes kept, only whitespace
                stripped). Room: {code("ProductBarcode(code PRIMARY KEY, productId)")}, so a code
                can never belong to two products.
              </>,
              "Saving a duplicate code shows “Barcode already in use” with “Move to this item”. The move removes the code from the other product on save. Codes are never silently shared.",
              "Turning Barcode Billing off hides UI only; no barcode rows are deleted, and the cart is untouched.",
              <>
                Camera permission is requested only when a scanner opens (billing or item form).
                Denied: manual entry plus a link to app settings. Camera error: retry plus manual
                entry.
              </>,
              <>
                Native scanning: CameraX {code("ImageAnalysis")} + ML Kit Barcode Scanning
                (EAN-13/8, UPC-A/E, Code 128, QR), with torch through{" "}
                {code("CameraControl.enableTorch")}. The prototype's demo chips stand in for the
                camera and are labelled as simulated.
              </>,
              "The scanner and its sheets work on the same cart as tap-to-bill. Done Scanning returns to Billing with the bill bar updated.",
            ]}
          />
        </div>
      </Spec>

      <Spec title="Compose mapping">
        <Table
          head={["Figma component", "Composable", "Key parameters"]}
          rows={[
            [
              "Floating app bar",
              "PillTopBar",
              "title, subtitle, leading (logo | back), actions (Settings gear + overflow on Billing)",
            ],
            [
              "Bottom navigation",
              "CapsuleNavBar",
              "selected, barcodeEnabled, onScan; Layout: four equal weights (OFF) or Row(weight 1, 76.dp, weight 1) + offset scanner (ON)",
            ],
            [
              "Scanner button",
              "ScanFab",
              "onClick, size = 64.dp, ring = background, graphicsLayer scale on press",
            ],
            [
              "History search row",
              "HistorySearchRow",
              "query; full width in both barcode modes, height 48.dp",
            ],
            [
              "Barcode scanner",
              "BarcodeScannerScreen",
              "mode: Bill | Assign, continuous, onResult(code); CameraX PreviewView + ML Kit analyzer",
            ],
            ["Bill bar", "CurrentBillBar", "itemCount, total, onClick"],
            [
              "Product pill",
              "ProductPill",
              "name, priceLabel, visual: Emoji | Image | None, bg: Color, badge?, onClick, onLongClick (combinedClickable)",
            ],
            ["Category pill", "CategoryPill", "label, selected, isDefault, onLongClick"],
            [
              "Quick quantity sheet",
              "QuantityPriceSheet",
              "product, line?, onAdd(qty, rate, customPrice?, saveDefault)",
            ],
            [
              "Text / currency field",
              "BillTextField",
              "label, prefix, suffix, error, optional, keyboardType",
            ],
            [
              "Receipt",
              "ReceiptRenderer",
              "bill: BillSnapshot, format: Digital | Pdf | Thermal58 | Thermal80",
            ],
          ]}
        />
      </Spec>

      <div className="grid gap-6 lg:grid-cols-2">
        <Spec title="Design tokens · Kotlin">
          <pre className="overflow-x-auto rounded-[18px] bg-[#101310] p-4 font-mono text-[11.5px] leading-relaxed text-[#c4f0d8]">
            {KOTLIN}
          </pre>
        </Spec>
        <Spec title="Data integrity & offline">
          <Rules
            items={[
              <>
                Bills store a full snapshot: line name, visual, unit, qty, rate, customPrice, rule
                total, and store name/address/GSTIN at that time. Editing or deleting products never
                changes old bills.
              </>,
              <>
                Room tables: {code("Product")}, {code("Category")},{" "}
                {code("ProductCategoryCrossRef")}, {code("Bill")}, {code("BillLine")},{" "}
                {code("Settings")} (DataStore).
              </>,
              "Selected online images are downloaded, resized to 256 px WebP and stored in app files. Pills read only local URIs.",
              "Backups: a zip of the Room DB + images + settings, optionally AES-encrypted with a password; saved through ACTION_CREATE_DOCUMENT (local or Drive). Restore validates schema version before the replace warning.",
              "Update check: a manual GitHub Releases API call when the button is tapped. No WorkManager jobs, notifications or forced updates. The APK installs through PackageInstaller with user confirmation.",
              "Home-screen shortcut: ShortcutManagerCompat.requestPinShortcut with the owner's label and logo. The launcher identity of the installed app is unchanged.",
            ]}
          />
        </Spec>
      </div>

      <Spec title="Accessibility checklist">
        <div className="grid gap-x-8 sm:grid-cols-2">
          <Rules
            items={[
              "All tappables ≥ 48 dp (icon buttons 40–44 dp visual inside a 48 dp target)",
              "Text contrast ≥ 4.5:1; pill text auto-switches on custom colours",
              "Amounts use tabular figures and Indian grouping (₹1,24,560.50)",
              "Errors always include text, never colour alone",
            ]}
          />
          <Rules
            items={[
              "Pill names wrap to 2 lines; layouts grow with 200% font scale",
              "Long-press actions are also reachable from menus (Items edit, cart edit)",
              "Destructive actions are separated and always confirmed",
              "contentDescription on visuals: “Chicken, ₹160 per kg, 2 kg in bill”",
            ]}
          />
        </div>
      </Spec>
    </div>
  );
}
