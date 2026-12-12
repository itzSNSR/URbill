import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { ArrowLeft, Monitor, Moon, Play, RotateCcw, Sun } from "lucide-react";
import PhoneApp, { type PhoneApi } from "../proto/PhoneApp";
import { PRESETS, presetById } from "../proto/presets";
import { type AppState, baseState, withBarcode } from "../proto/state";
import { SAMPLE_CART } from "../proto/data";
import { cx } from "../proto/ui";

const newStore = (): AppState => ({
  ...baseState(),
  products: [],
  categories: [{ id: "all", name: "All" }],
  bills: [],
  stack: [{ type: "welcome" }],
});

export const FLOWS: { id: string; title: string; steps: string[]; make: () => AppState }[] = [
  {
    id: "f1",
    title: "Welcome → Store setup → Main billing",
    steps: [
      "Tap “Create new store”",
      "Type a store name: the app name is suggested live",
      "Optionally pick a logo or customise the name",
      "Tap “Start billing”",
    ],
    make: newStore,
  },
  {
    id: "f2",
    title: "Items → Add product → emoji & colour → Save → appears in All",
    steps: [
      "Tap “Add New Item”",
      "Type “Chicken”: emoji and image suggestions appear",
      "Pick 🍗 and a peach pill colour",
      "Enter a price and tap “Save product”",
      "Open Billing: it is in All",
    ],
    make: () => ({ ...baseState(), tab: "items" }),
  },
  {
    id: "f3",
    title: "Create category → select products → set as default",
    steps: [
      "Tap the dashed + pill",
      "Name it, turn on “Open this category on start”",
      "Tap “Create and add items”, tick products, Done",
      "A star marks the default; long-press to change it",
    ],
    make: () => baseState(),
  },
  {
    id: "f4",
    title: "Chicken → 2 kg → Custom Price ₹240 → Add to bill",
    steps: [
      "Tap the Chicken pill",
      "Tap the 2kg quick pill",
      "Turn on Custom Price",
      "Enter 240 and tap “Add to Bill”",
    ],
    make: () => baseState(),
  },
  {
    id: "f5",
    title: "View bill → Checkout → UPI → Approve without QR",
    steps: [
      "Tap “View Bill”, then “Checkout”",
      "Choose UPI, then “Continue to UPI”",
      "The QR stays hidden; tap “Approve payment”",
      "Confirm “Yes, received”",
    ],
    make: () => ({ ...baseState(), cart: SAMPLE_CART }),
  },
  {
    id: "f6",
    title: "Checkout → UPI → Show QR → Manual approval",
    steps: [
      "Tap “Show QR with amount”",
      "The customer scans the demo QR",
      "Tap “Approve payment” and confirm",
    ],
    make: () => presetById("upi-hidden").make(),
  },
  {
    id: "f7",
    title: "Complete bill → WhatsApp or Android share",
    steps: [
      "Tap “Send receipt to Anil” for a prefilled chat",
      "Or tap Share for the Android share menu",
      "Tap “View Bill” for receipt formats",
    ],
    make: () => presetById("complete").make(),
  },
  {
    id: "f8",
    title: "History → open a previous bill",
    steps: [
      "Filter by Unpaid or UPI",
      "Tap any bill to see its full receipt",
      "Print, share, or mark credit as paid",
    ],
    make: () => ({ ...baseState(), tab: "history" }),
  },
  {
    id: "f9",
    title: "Sales → change date range",
    steps: [
      "Switch Daily / Weekly / Monthly / Yearly",
      "Tap Custom and pick dates on the calendar",
      "Tap a bar for its exact value",
    ],
    make: () => ({ ...baseState(), tab: "sales" }),
  },
  {
    id: "f10",
    title: "Settings → Backup → Export or restore",
    steps: [
      "Tap the gear icon in the top bar",
      "Open “Backup & restore”",
      "Tap “Export complete backup” to watch progress",
      "Or “Import complete backup” to see the warning",
    ],
    make: () => baseState(),
  },
  {
    id: "f11",
    title: "Settings → About → Check for Update",
    steps: [
      "Tap the gear icon in the top bar",
      "Open About",
      "Tap “Check for Update” (manual only)",
      "Download → progress → Install",
    ],
    make: () => baseState(),
  },
  {
    id: "f12",
    title: "Settings → Barcode Billing ON → Scan → Complete bill",
    steps: [
      "Tap the gear (top right) and turn on Barcode Billing",
      "Go Back: the scanner now sits in the centre of the nav",
      "Tap the scanner and allow the camera",
      "Tap “Milk” or “Chicken · weighed” to simulate a scan",
      "Done Scanning → View Bill → Checkout → Confirm cash",
    ],
    make: () => ({ ...baseState(), cart: SAMPLE_CART.slice(0, 2) }),
  },
  {
    id: "f13",
    title: "Settings → Barcode Billing OFF → scanner hidden",
    steps: [
      "Tap the gear and turn off Barcode Billing",
      "Go Back: the scanner is gone; all four navigation tabs remain",
      "Open History: search remains full width",
      "Product barcodes and the cart are untouched",
    ],
    make: () => withBarcode({ ...baseState(), cart: SAMPLE_CART }),
  },
  {
    id: "f14",
    title: "Barcode ON → History → Statistics → back",
    steps: [
      "Tap “Statistics” in the bottom navigation",
      "Change the date range",
      "Tap History to return to the bill list",
    ],
    make: () => withBarcode({ ...baseState(), tab: "history" }),
  },
  {
    id: "f15",
    title: "Scan an unknown barcode → create or link item",
    steps: [
      "Tap “Unknown item” to simulate a scan",
      "Choose Create new item (barcode prefilled) or Link to existing item",
      "Save: it is added to the bill and you return to scanning",
    ],
    make: () => presetById("scanner").make(),
  },
];

const describe = (s: AppState) => {
  const top = s.stack[s.stack.length - 1];
  const base = top ? top.type : `${s.tab} tab`;
  return [base, s.sheet && `sheet: ${s.sheet.type}`, s.dialog && `dialog: ${s.dialog.type}`]
    .filter(Boolean)
    .join(" · ");
};

export default function Prototype({ startId }: { startId?: string | null }) {
  const api = useRef<PhoneApi | null>(null);
  const [flow, setFlow] = useState<string | null>(startId ? null : "f12");
  const [preset, setPreset] = useState<string | null>(startId ?? null);
  const [nonce, setNonce] = useState(0);
  const [where, setWhere] = useState("");
  const [theme, setTheme] = useState<AppState["theme"]>("light");
  const [vh, setVh] = useState(() => window.innerHeight);
  useEffect(() => {
    const r = () => setVh(window.innerHeight);
    window.addEventListener("resize", r);
    return () => window.removeEventListener("resize", r);
  }, []);
  useEffect(() => {
    if (startId) {
      setPreset(startId);
      setFlow(null);
    }
  }, [startId]);
  const initial = useMemo(() => {
    const base = preset ? presetById(preset).make() : FLOWS.find((f) => f.id === flow)!.make();
    return { ...base, theme };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [flow, preset, nonce]);
  const onChange = useCallback((s: AppState) => setWhere(describe(s)), []);
  const scale = Math.min(1, Math.max(0.6, (vh - 64) / 872));
  const setT = (t: AppState["theme"]) => {
    setTheme(t);
    api.current?.set((x) => ({ ...x, theme: t }));
  };
  const active = FLOWS.find((f) => f.id === flow);

  return (
    <div className="flex flex-col gap-8 xl:flex-row xl:items-start">
      <div className="order-2 w-full space-y-2 xl:order-1 xl:w-[340px] xl:shrink-0">
        <p className="px-1 font-mono text-[11px] font-semibold tracking-wider text-[#7d857b] uppercase">
          Workflows
        </p>
        {FLOWS.map((f, i) => {
          const on = f.id === flow;
          return (
            <button
              key={f.id}
              type="button"
              onClick={() => {
                setPreset(null);
                setFlow(f.id);
                setNonce((n) => n + 1);
              }}
              className={cx(
                "w-full rounded-[22px] p-4 text-left transition-colors",
                on ? "bg-[#202420] text-white" : "bg-white text-[#202420] hover:bg-[#f1f3ee]",
              )}
            >
              <div className="flex items-start gap-3">
                <span
                  className={cx(
                    "mt-0.5 grid h-6 w-6 shrink-0 place-items-center rounded-full font-mono text-[11px] font-bold",
                    on ? "bg-[#8BD5B0] text-[#00391f]" : "bg-[#E0EDC9] text-[#0d3b29]",
                  )}
                >
                  {i + 1}
                </span>
                <span className="text-[13.5px] leading-snug font-semibold">{f.title}</span>
              </div>
              {on && (
                <ol className="mt-3 space-y-1.5 pl-9 text-[12.5px] leading-snug text-white/80">
                  {f.steps.map((s, j) => (
                    <li key={j} className="flex gap-2">
                      <span className="text-[#8BD5B0]">{j + 1}.</span>
                      {s}
                    </li>
                  ))}
                </ol>
              )}
            </button>
          );
        })}
      </div>

      <div className="order-1 flex flex-col items-center xl:order-2 xl:sticky xl:top-6">
        <PhoneApp
          key={`${flow}-${preset}-${nonce}`}
          initial={initial}
          scale={scale}
          api={api}
          onChange={onChange}
        />
      </div>

      <div className="order-3 w-full space-y-4 xl:w-[260px] xl:shrink-0">
        <div className="rounded-[22px] bg-white p-4">
          <p className="font-mono text-[11px] font-semibold tracking-wider text-[#7d857b] uppercase">
            Now showing
          </p>
          <p className="mt-1 text-[14px] font-semibold text-[#202420]">
            {active ? active.title : presetById(preset!)?.title}
          </p>
          <p className="mt-1 font-mono text-[11.5px] text-[#246B50]">{where}</p>
        </div>
        <div className="rounded-[22px] bg-white p-4">
          <p className="mb-2 font-mono text-[11px] font-semibold tracking-wider text-[#7d857b] uppercase">
            Theme
          </p>
          <div className="grid grid-cols-3 gap-1 rounded-full bg-[#f1f3ee] p-1">
            {(
              [
                ["light", Sun],
                ["dark", Moon],
                ["system", Monitor],
              ] as const
            ).map(([t, I]) => (
              <button
                key={t}
                type="button"
                onClick={() => setT(t)}
                className={cx(
                  "flex h-9 items-center justify-center gap-1 rounded-full text-[12px] font-semibold capitalize",
                  theme === t ? "bg-[#202420] text-white" : "text-[#555d54]",
                )}
              >
                <I size={13} /> {t}
              </button>
            ))}
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => api.current?.back()}
            className="flex h-11 items-center justify-center gap-1.5 rounded-full bg-white text-[13px] font-semibold text-[#202420] hover:bg-[#f1f3ee]"
          >
            <ArrowLeft size={15} /> Back
          </button>
          <button
            type="button"
            onClick={() => setNonce((n) => n + 1)}
            className="flex h-11 items-center justify-center gap-1.5 rounded-full bg-white text-[13px] font-semibold text-[#202420] hover:bg-[#f1f3ee]"
          >
            <RotateCcw size={15} /> Restart
          </button>
        </div>
        <p className="px-1 text-[11.5px] leading-snug text-[#7d857b]">
          “Back” works like the Android back gesture: it closes the dialog, then the sheet, then
          goes back a screen. Right-click (or press and hold) a product or category to long-press.
        </p>
        <div className="rounded-[22px] bg-white p-4">
          <label
            className="font-mono text-[11px] font-semibold tracking-wider text-[#7d857b] uppercase"
            htmlFor="jump"
          >
            Jump to any screen
          </label>
          <select
            id="jump"
            value={preset ?? ""}
            onChange={(e) => {
              setFlow(null);
              setPreset(e.target.value);
              setNonce((n) => n + 1);
            }}
            className="mt-2 h-11 w-full rounded-full border border-black/10 bg-[#f7f8f5] px-3 text-[13px] font-medium"
          >
            <option value="" disabled>
              Choose a screen…
            </option>
            {PRESETS.map((p) => (
              <option key={p.id} value={p.id}>
                {p.n ? `#${String(p.n).padStart(2, "0")} ` : "· "}
                {p.title}
              </option>
            ))}
          </select>
          <p className="mt-2 flex items-center gap-1 text-[11.5px] text-[#7d857b]">
            <Play size={11} /> Every screen stays interactive from there.
          </p>
        </div>
      </div>
    </div>
  );
}
