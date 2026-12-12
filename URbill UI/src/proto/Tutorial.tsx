import { useState } from "react";
import { ArrowRight, Archive, Grid2x2, List, MousePointer2, Plus, ScanBarcode, Tag, X } from "lucide-react";
import { useApp } from "./state";
import { Btn, IconBtn, Toggle, cx } from "./ui";

export interface TutorialStep {
  title: string;
  body: string;
  /** Small animated demonstration shown inside the coach mark. */
  demo:
    | "qty"
    | "layout"
    | "exact"
    | "price"
    | "category"
    | "scan"
    | "archive"
    | "unarchive";
}

export interface TutorialDef {
  id: string;
  title: string;
  sub: string;
  steps: TutorialStep[];
}

export const TUTORIALS: TutorialDef[] = [
  {
    id: "qty",
    title: "Adding and reducing quantity",
    sub: "Billing · product cards",
    steps: [
      {
        title: "Tap plus to add one more",
        body: "Each card has its own quantity control. Plus adds one piece, or 250 g for weight items.",
        demo: "qty",
      },
      {
        title: "Minus never deletes at once",
        body: "Minus lowers the quantity. The item leaves the bill only when the quantity reaches zero, and you can Undo.",
        demo: "qty",
      },
    ],
  },
  {
    id: "layout",
    title: "List and Grid",
    sub: "Billing · layout switch",
    steps: [
      {
        title: "Two layouts, same bill",
        body: "Switch between List and Grid beside the search field. Your cart, quantities and category stay exactly the same.",
        demo: "layout",
      },
    ],
  },
  {
    id: "exact",
    title: "Exact quantities",
    sub: "Billing · quantity sheet",
    steps: [
      {
        title: "Tap the quantity",
        body: "Open the quantity sheet to type an exact value. For kg and litres you can switch between g, ml and the base unit.",
        demo: "exact",
      },
    ],
  },
  {
    id: "price",
    title: "Custom price for this bill",
    sub: "Current bill · Edit Price",
    steps: [
      {
        title: "Edit Price changes one line only",
        body: "Turn on Custom Price and type the final amount. The product's normal price stays unchanged for future bills.",
        demo: "price",
      },
    ],
  },
  {
    id: "category",
    title: "Managing categories",
    sub: "Billing · category row",
    steps: [
      {
        title: "Long-press a category",
        body: "Rename, reorder, set as default or delete. Deleting a category never deletes products. Use the Manage button if long-press is hard.",
        demo: "category",
      },
    ],
  },
  {
    id: "scan",
    title: "Barcode scanning",
    sub: "Settings · Barcode & Scanner",
    steps: [
      {
        title: "Turn on Barcode Billing",
        body: "A raised scanner joins the bottom bar. On Items the same button becomes Plus and opens Add Item.",
        demo: "scan",
      },
      {
        title: "Scan, check, bill",
        body: "Known barcodes open the product, measured items ask for weight, and unknown codes let you create or link an item.",
        demo: "scan",
      },
    ],
  },
  {
    id: "archive",
    title: "Archive a bill",
    sub: "History · swipe left",
    steps: [
      {
        title: "Swipe left to reveal Archive",
        body: "A swipe only reveals the button. The bill moves to Archived Bills after you tap it, and Undo is available.",
        demo: "archive",
      },
    ],
  },
  {
    id: "unarchive",
    title: "Unarchive a bill",
    sub: "Settings · Data & Storage",
    steps: [
      {
        title: "Archived Bills keeps records",
        body: "Open Archived Bills from Data & Storage. Swipe a row for Unarchive or Delete. Delete asks for confirmation first.",
        demo: "unarchive",
      },
    ],
  },
];

function Demo({ kind }: { kind: TutorialStep["demo"] }) {
  const hand = (
    <span className="anim-pop absolute -right-1 -bottom-1 grid h-8 w-8 place-items-center rounded-full bg-ink text-bg shadow-e2">
      <MousePointer2 size={15} />
    </span>
  );
  if (kind === "qty")
    return (
      <div className="relative flex items-center gap-2 rounded-[20px] bg-peach p-2.5 text-ink">
        <span className="text-[22px]">🍗</span>
        <span className="flex-1 text-[12px] leading-tight font-medium">Chicken</span>
        <span className="flex items-center gap-1 rounded-full bg-white/45 p-0.5">
          <span className="grid h-7 w-7 place-items-center rounded-full bg-white">−</span>
          <span className="tnum min-w-7 text-center text-[12px] font-bold">1 kg</span>
          <span className="anim-bump grid h-7 w-7 place-items-center rounded-full bg-primary text-on-primary">
            <Plus size={14} />
          </span>
        </span>
        {hand}
      </div>
    );
  if (kind === "layout")
    return (
      <div className="relative flex items-center justify-center gap-2 rounded-[20px] bg-surface-2 p-4">
        <span className="grid h-10 w-10 place-items-center rounded-full bg-surface shadow-e1">
          <List size={18} />
        </span>
        <span className="h-8 w-px bg-line" />
        <span className="grid h-10 w-10 place-items-center rounded-full bg-primary text-on-primary shadow-e1">
          <Grid2x2 size={18} />
        </span>
        {hand}
      </div>
    );
  if (kind === "exact")
    return (
      <div className="relative rounded-[20px] bg-surface-2 p-3">
        <div className="flex items-center gap-2">
          <span className="grid h-9 w-9 place-items-center rounded-full bg-surface">−</span>
          <span className="flex h-11 flex-1 items-center justify-center rounded-full border border-primary bg-surface text-[20px] font-bold">
            1.5 <span className="ml-1 text-[12px] font-medium text-ink-3">kg</span>
          </span>
          <span className="grid h-9 w-9 place-items-center rounded-full bg-primary text-on-primary">+</span>
        </div>
        {hand}
      </div>
    );
  if (kind === "price")
    return (
      <div className="relative space-y-2 rounded-[20px] bg-surface-2 p-3">
        <div className="flex items-center justify-between">
          <span className="text-[12px] font-medium">Custom Price</span>
          <Toggle on onChange={() => {}} label="Custom Price preview" />
        </div>
        <div className="rounded-full border border-primary bg-surface px-4 py-2 text-[13px] font-semibold">₹240</div>
        <p className="text-[10.5px] text-ink-3">Normal ₹320 · this bill only</p>
        {hand}
      </div>
    );
  if (kind === "category")
    return (
      <div className="relative flex flex-wrap gap-2 rounded-[20px] bg-surface-2 p-3">
        {["All", "Meat", "Grocery"].map((c, i) => (
          <span key={c} className={cx("rounded-full px-3 py-1.5 text-[11.5px] font-semibold", i === 1 ? "bg-ink text-bg" : "bg-surface")}>
            {c}
          </span>
        ))}
        <span className="relative grid h-8 w-8 place-items-center rounded-full border border-dashed border-ink-3">
          <Plus size={14} />
          {hand}
        </span>
      </div>
    );
  if (kind === "scan")
    return (
      <div className="relative flex flex-col items-center gap-2 rounded-[20px] bg-surface-2 p-4">
        <span className="relative grid h-14 w-14 place-items-center rounded-2xl border-2 border-primary bg-surface">
          <ScanBarcode size={26} className="text-primary" />
          <span className="absolute inset-x-1 top-1 h-0.5 animate-bounce bg-primary/70" />
        </span>
        <span className="text-[11px] text-ink-3">Point the camera at the barcode</span>
        {hand}
      </div>
    );
  return (
    <div className="relative overflow-hidden rounded-[20px] bg-surface-2 p-3">
      <div className="flex items-center gap-2 rounded-[14px] bg-surface p-2 shadow-e1">
        <span className="grid h-9 w-9 place-items-center rounded-full bg-info-soft text-info">
          <Archive size={16} />
        </span>
        <span className="flex-1">
          <span className="block text-[12px] font-semibold">{kind === "archive" ? "MS-1048 · ₹548" : "MS-1037 · ₹230"}</span>
          <span className="block text-[10px] text-ink-3">{kind === "archive" ? "Paid · UPI" : "Archived · Paid"}</span>
        </span>
      </div>
      <div className="mt-2 ml-auto flex w-fit animate-pulse items-center gap-1 rounded-full bg-ink px-3 py-1.5 text-[11px] font-semibold text-bg">
        {kind === "archive" ? <Archive size={12} /> : <Tag size={12} />}
        {kind === "archive" ? "Archive" : "Unarchive"}
      </div>
      {hand}
    </div>
  );
}

/** Short coach-mark overlay. Never blocks billing for more than a few taps. */
export function TutorialOverlay() {
  const { s, set, nav } = useApp();
  const [step, setStep] = useState(0);
  if (!s.tutorial) return null;
  const t = TUTORIALS.find((x) => x.id === s.tutorial);
  if (!t) return null;
  const st = t.steps[step] ?? t.steps[0];
  const last = step >= t.steps.length - 1;
  const close = (done: boolean) =>
    set((x) => ({
      ...x,
      tutorial: null,
      tutorialsSeen: done ? [...new Set([...x.tutorialsSeen, t.id])] : x.tutorialsSeen,
    }));
  return (
    <div className="absolute inset-0 z-[70] flex flex-col justify-end bg-black/45 px-4 pb-5 backdrop-blur-[1.5px]" role="dialog" aria-label={`${t.title} tutorial`}>
      <button
        type="button"
        aria-label="Close tutorial"
        className="absolute inset-0"
        onClick={() => close(false)}
      />
      <div className="anim-pop relative rounded-[28px] bg-surface p-4 shadow-e3">
        <div className="mb-3 flex items-center gap-2">
          <span className="rounded-full bg-primary-soft px-2.5 py-1 text-[10.5px] font-bold tracking-wide text-on-primary-soft uppercase">
            {t.sub}
          </span>
          <span className="flex-1" />
          <span className="tnum text-[11.5px] font-semibold text-ink-3">
            {step + 1}/{t.steps.length}
          </span>
          <IconBtn icon={X} label="Skip tutorial" size={32} onClick={() => close(false)} />
        </div>
        <h3 className="text-[18px] leading-tight font-semibold">{st.title}</h3>
        <p className="mt-1 text-[13.5px] leading-snug text-ink-2">{st.body}</p>
        <div className="mt-3">
          <Demo key={st.title} kind={st.demo} />
        </div>
        <div className="mt-4 flex items-center gap-2">
          <div className="flex flex-1 gap-1">
            {t.steps.map((_, i) => (
              <span key={i} className={cx("h-1.5 rounded-full transition-all", i === step ? "w-5 bg-primary" : "w-1.5 bg-line")} />
            ))}
          </div>
          <Btn variant="text" size="sm" onClick={() => close(false)}>
            Skip
          </Btn>
          <Btn
            size="sm"
            trailing={last ? undefined : ArrowRight}
            onClick={() => (last ? (close(true), nav.toast("Tutorial complete · replay it in Settings → Tutorials")) : setStep(step + 1))}
          >
            {last ? "Got it" : "Next"}
          </Btn>
        </div>
      </div>
    </div>
  );
}
