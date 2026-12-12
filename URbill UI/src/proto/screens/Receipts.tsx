import { useRef, useState } from "react";
import {
  Check,
  Copy,
  Download,
  FileText,
  Image as ImageIcon,
  MessageCircle,
  Pencil,
  Printer,
  ReceiptText,
  RotateCcw,
  Share2,
  Trash2,
  Upload,
} from "lucide-react";
import {
  STATUS_META,
  cartSubtotal,
  fmtQty,
  inr,
  lineTotal,
  unitSuffix,
  type Bill,
  type PaperSize,
  type ReceiptTemplate,
} from "../data";
import { type AppState, hasTax, taxIdText, taxPartsFor, useApp } from "../state";
import {
  Btn,
  Chip,
  Choice,
  IconBtn,
  Note,
  Screen,
  Sheet,
  StatusStamp,
  StoreLogo,
  TopBar,
  cx,
} from "../ui";

const METHOD: Record<string, string> = { cash: "Cash", upi: "UPI", credit: "Credit / Pay later", custom: "Custom payment" };
const methodLabel = (b: Bill) => (b.method === "custom" ? b.methodName || "Custom payment" : METHOD[b.method] ?? "Other");

/** Demo signature image (SVG data URL). No external file is needed. */
export const DEMO_SIGNATURE =
  "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 60'><path d='M8 42 C 26 6, 40 54, 56 30 S 78 8, 92 36 S 118 50, 132 22 S 158 12, 188 32' fill='none' stroke='%231d211c' stroke-width='2.6' stroke-linecap='round'/><path d='M30 50 H 168' fill='none' stroke='%231d211c' stroke-width='1.2' stroke-linecap='round'/></svg>";

const PAPER_LABEL: Record<PaperSize, string> = { a4: "A4", a5: "A5", "58": "58 mm", "80": "80 mm" };
const TEMPLATE_LABEL: Record<ReceiptTemplate, string> = { modern: "Modern", minimal: "Minimal", thermal: "Thermal" };

/** The receipt is always a white document, even in the dark app theme. */
export function ReceiptDoc({
  s,
  b,
  template,
  paper,
  compact,
}: {
  s: AppState;
  b: Bill;
  template: ReceiptTemplate;
  paper: PaperSize;
  compact?: boolean;
}) {
  const st = s.store;
  const sub = cartSubtotal(b.items);
  const taxes = taxPartsFor(s, sub - b.discount);
  const taxId = taxIdText(s);
  const taxInvoice = hasTax(s);
  const paid = b.method === "cash" ? (b.received ?? b.total) : b.status === "paid" ? b.total : (b.paid ?? 0);
  const due = Math.max(0, Math.round((b.total - Math.min(paid, b.total)) * 100) / 100);
  const narrow = paper === "58" || paper === "80";
  const w = paper === "58" ? 228 : paper === "80" ? 310 : paper === "a5" ? 340 : undefined;
  const sig = s.showSignature && s.signature && (!s.signaturePaidOnly || b.status === "paid");
  const showCustomer = !!(b.customer || b.phone);

  if (template === "thermal" || narrow) {
    const thermal = template === "thermal";
    return (
      <div
        className={cx(
          "mx-auto bg-white text-black shadow-e2",
          thermal ? "font-mono" : "font-sans",
          narrow ? "w-full" : "w-full max-w-[560px] rounded-[4px]",
        )}
        style={{ width: w, maxWidth: "100%", fontSize: narrow ? 10.5 : 11.5 }}
      >
        <div className={cx("px-4 py-5", !narrow && "px-8 py-8")}>
          <div className="text-center">
            {s.showLogo && st.logo && (
              <div className="mb-1.5 flex justify-center">
                <StoreLogo v={st.logo} size={narrow ? 30 : 40} />
              </div>
            )}
            <div className={cx("font-bold uppercase", thermal ? "tracking-[0.12em]" : "tracking-wide")} style={{ fontSize: narrow ? 13 : 17 }}>
              {st.name}
            </div>
            {st.address && <div className="mt-0.5 text-[#4c534b]">{st.address}</div>}
            <div className="text-[#4c534b]">{[st.phone, taxId].filter(Boolean).join(" · ")}</div>
          </div>
          <div className="my-2 border-t border-dashed border-black/50" />
          <div className="flex justify-between">
            <span>Bill {b.no}</span>
            <span>{b.time}</span>
          </div>
          <div className="flex justify-between">
            <span>{b.date}</span>
            <span>{taxInvoice ? "TAX INVOICE" : "BILL"}</span>
          </div>
          {showCustomer && (
            <div className="mt-1 border-t border-dashed border-black/40 pt-1.5">
              {b.customer && <div>Customer: {b.customer}</div>}
              {b.phone && <div>WhatsApp: +91 {b.phone}</div>}
            </div>
          )}
          <div className="my-2 border-t border-dashed border-black/50" />
          {narrow ? (
            b.items.map((l) => (
              <div key={l.id} className="mb-1">
                <div className="font-semibold">{l.name}</div>
                <div className="flex justify-between pl-2">
                  <span>
                    {fmtQty(l.qty, l.unit, l.customUnit).replace("× ", "")} × {inr(l.rate)}
                    {unitSuffix(l.unit, l.customUnit)}
                  </span>
                  <span>{inr(lineTotal(l), true)}</span>
                </div>
              </div>
            ))
          ) : (
            <table className="w-full">
              <thead>
                <tr className="border-b border-black/60 text-left">
                  <th className="py-1 font-semibold">Item</th>
                  <th className="py-1 text-right font-semibold">Qty</th>
                  <th className="py-1 text-right font-semibold">Rate</th>
                  <th className="py-1 text-right font-semibold">Amount</th>
                </tr>
              </thead>
              <tbody>
                {b.items.map((l) => (
                  <tr key={l.id} className="border-b border-black/10">
                    <td className="py-1">{l.name}</td>
                    <td className="py-1 text-right">{fmtQty(l.qty, l.unit, l.customUnit).replace("× ", "")}</td>
                    <td className="py-1 text-right">{inr(l.rate)}</td>
                    <td className="py-1 text-right">{inr(lineTotal(l), true)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="my-2 border-t border-dashed border-black/50" />
          <div className="flex justify-between">
            <span>Subtotal</span>
            <span>{inr(sub, true)}</span>
          </div>
          {b.discount > 0 && (
            <div className="flex justify-between">
              <span>Discount</span>
              <span>− {inr(b.discount, true)}</span>
            </div>
          )}
          {taxes.map((t) => (
            <div key={t.key} className="flex justify-between">
              <span>{t.name} {t.rate}%</span>
              <span>{inr(t.amount, true)}</span>
            </div>
          ))}
          <div className="mt-1 flex justify-between border-t border-black/70 pt-1 font-bold" style={{ fontSize: narrow ? 13 : 15 }}>
            <span>TOTAL</span>
            <span>{inr(b.total, true)}</span>
          </div>
          <div className="mt-2 flex items-center justify-between">
            <span>{methodLabel(b)}</span>
            <StatusStamp status={b.status} size={narrow ? "sm" : "md"} />
          </div>
          {sig && (
            <div className="mt-1.5 flex flex-col items-end">
              <img src={s.signature!.kind === "image" ? s.signature!.src : DEMO_SIGNATURE} alt="Authorised signature" className="h-9 object-contain" />
              <span className="border-t border-black/40 pt-0.5 text-[8.5px] tracking-wide uppercase">Authorised signature</span>
            </div>
          )}
          {b.manualConfirm && <div className="mt-1 text-[9.5px] text-[#4c534b]">UPI confirmed manually by the shop · not bank verified</div>}
          {b.ref && <div className="text-[#4c534b]">Ref: {b.ref}</div>}
          <div className="mt-1 flex justify-between">
            <span>Amount paid</span>
            <span>{inr(Math.min(paid, b.total), true)}</span>
          </div>
          {due > 0 && (
            <div className="flex justify-between font-bold">
              <span>Outstanding</span>
              <span>{inr(due, true)}</span>
            </div>
          )}
          <div className="my-2 border-t border-dashed border-black/50" />
          {s.showReceiptFooter && s.thanks && <div className="text-center">{s.thanks}</div>}
          <div className="mt-1 text-center text-[8.5px] text-[#6b7269]">Billed with URbill · offline billing</div>
        </div>
      </div>
    );
  }

  const minimal = template === "minimal";
  return (
    <div
      className={cx("mx-auto w-full bg-white text-[#1d211c] shadow-e2", paper === "a4" ? "rounded-[2px]" : "rounded-[6px]")}
      style={{ width: w, maxWidth: "100%", aspectRatio: compact ? undefined : "1 / 1.414", minHeight: compact ? undefined : 300 }}
    >
      <div className={cx("flex h-full flex-col", paper === "a4" ? "p-6" : "p-5")} style={{ fontSize: paper === "a4" ? 11 : 10 }}>
        <div className={cx("flex items-start justify-between gap-3", !minimal && "border-b-2 border-[#1d211c] pb-3")}>
          <div className="flex gap-2.5">
            {s.showLogo && st.logo && <StoreLogo v={st.logo} size={paper === "a4" ? 38 : 30} />}
            <div>
              <div className={cx("font-semibold", minimal ? "tracking-[0.22em] uppercase" : "text-[15px] font-bold")} style={{ fontSize: minimal ? 12 : undefined }}>
                {st.name}
              </div>
              {st.address && <div className="mt-0.5 max-w-[190px] leading-tight text-[#5a6158]">{st.address}</div>}
              <div className="text-[#5a6158]">{[st.phone, taxId].filter(Boolean).join(" · ")}</div>
            </div>
          </div>
          <div className="text-right">
            <div className="text-[10px] tracking-[0.18em] text-[#7a8177] uppercase">{taxInvoice ? "Tax invoice" : "Bill"}</div>
            <div className="tnum text-[12px] font-semibold">{b.no}</div>
            <div className="text-[#5a6158]">
              {b.date} · {b.time}
            </div>
            <div className="mt-1.5 flex justify-end">
              <StatusStamp status={b.status} size={paper === "a4" ? "md" : "sm"} />
            </div>
            {sig && (
              <div className="mt-1 flex flex-col items-end">
                <img src={s.signature!.kind === "image" ? s.signature!.src : DEMO_SIGNATURE} alt="Authorised signature" className="h-8 object-contain" />
                <span className="border-t border-[#1d211c]/40 pt-0.5 text-[7.5px] tracking-[0.12em] text-[#5a6158] uppercase">Authorised</span>
              </div>
            )}
          </div>
        </div>

        {showCustomer && (
          <div className={cx("mt-2.5 text-[#5a6158]", !minimal && "rounded-[6px] bg-[#F5F7F3] px-2.5 py-1.5")}>
            <span className="text-[9px] tracking-[0.14em] uppercase">Billed to</span>
            <div className="text-[11px] font-semibold text-[#1d211c]">
              {b.customer}
              {b.phone ? ` · +91 ${b.phone}` : ""}
            </div>
          </div>
        )}

        <table className="tnum mt-3 w-full">
          <thead>
            <tr className={cx("text-left", minimal ? "border-b border-[#1d211c]" : "bg-[#EEF2EA]")}>
              <th className={cx("py-1 pl-1 text-[9px] font-semibold tracking-[0.08em] uppercase", !minimal && "rounded-l-[4px]")}>Item</th>
              <th className="py-1 text-right text-[9px] font-semibold tracking-[0.08em] uppercase">Qty</th>
              <th className="py-1 text-right text-[9px] font-semibold tracking-[0.08em] uppercase">Rate</th>
              <th className={cx("py-1 pr-1 text-right text-[9px] font-semibold tracking-[0.08em] uppercase", !minimal && "rounded-r-[4px]")}>Amount</th>
            </tr>
          </thead>
          <tbody>
            {b.items.map((l) => (
              <tr key={l.id} className="border-b border-[#E4E8E0]">
                <td className="py-1.5 pl-1">
                  {l.name}
                  {l.custom !== null && <span className="text-[8.5px] text-[#7a8177]"> (custom price)</span>}
                </td>
                <td className="py-1.5 text-right">{fmtQty(l.qty, l.unit, l.customUnit).replace("× ", "")}</td>
                <td className="py-1.5 text-right">{inr(l.rate)}</td>
                <td className="py-1.5 pr-1 text-right">{inr(lineTotal(l), true)}</td>
              </tr>
            ))}
          </tbody>
        </table>

        <div className="tnum mt-3 ml-auto w-[58%] space-y-0.5">
          <div className="flex justify-between text-[#5a6158]">
            <span>Subtotal</span>
            <span>{inr(sub, true)}</span>
          </div>
          {b.discount > 0 && (
            <div className="flex justify-between text-[#5a6158]">
              <span>Discount</span>
              <span>− {inr(b.discount, true)}</span>
            </div>
          )}
          {taxes.map((t) => (
            <div key={t.key} className="flex justify-between text-[#5a6158]">
              <span>{t.name} {t.rate}%</span>
              <span>{inr(t.amount, true)}</span>
            </div>
          ))}
          <div className={cx("flex justify-between pt-1 text-[14px] font-bold", minimal ? "border-t border-[#1d211c]" : "border-t-2 border-[#1d211c]")}>
            <span>Total</span>
            <span>{inr(b.total, true)}</span>
          </div>
          <div className="flex justify-between text-[#5a6158]">
            <span>{methodLabel(b)}</span>
            <span>Paid {inr(Math.min(paid, b.total), true)}</span>
          </div>
          {due > 0 && (
            <div className="flex justify-between font-semibold text-[#8a5a00]">
              <span>Outstanding</span>
              <span>{inr(due, true)}</span>
            </div>
          )}
          {b.manualConfirm && <div className="text-right text-[8.5px] text-[#5a6158]">UPI confirmed manually · not bank verified</div>}
          {b.ref && <div className="text-right text-[8.5px] text-[#5a6158]">Ref {b.ref}</div>}
        </div>

        <div className="mt-auto pt-3">
          {s.showReceiptFooter && s.thanks && (
            <div className={cx("text-center text-[#5a6158]", minimal ? "mt-3 text-[9px] tracking-[0.2em] uppercase" : "mt-2 text-[10px]")}>{s.thanks}</div>
          )}
          <div className="mt-1 text-center text-[8px] text-[#8c938a]">URbill · {PAPER_LABEL[paper]} · {TEMPLATE_LABEL[template]}</div>
        </div>
      </div>
    </div>
  );
}

/* ---------------- receipt screen ---------------- */

const ACTIONS = [
  { id: "save", label: "Save PDF", icon: Download },
  { id: "sharePdf", label: "Share PDF", icon: FileText },
  { id: "whatsapp", label: "WhatsApp", icon: MessageCircle },
  { id: "print", label: "Print", icon: Printer },
  { id: "shareText", label: "Share Text", icon: Share2 },
] as const;

export function ReceiptScreen({ p }: { p?: { no?: string; template?: ReceiptTemplate; paper?: PaperSize } }) {
  const { s, set, nav } = useApp();
  const b = s.bills.find((x) => x.no === p?.no) ?? s.bills[0];
  const [template, setTemplate] = useState<ReceiptTemplate>(p?.template ?? s.receiptTemplate);
  const [paper, setPaper] = useState<PaperSize>(p?.paper ?? s.paper);
  const [action, setAction] = useState<(typeof ACTIONS)[number]["id"] | null>(null);
  const pickT = (t: ReceiptTemplate) => {
    setTemplate(t);
    set((x) => ({ ...x, receiptTemplate: t }));
  };
  const pickP = (v: PaperSize) => {
    setPaper(v);
    set((x) => ({ ...x, paper: v }));
  };
  return (
    <Screen
      header={<TopBar title="Receipt" sub={`${b.no} · white document`} onBack={nav.pop} />}
      footer={
        <div className="grid grid-cols-5 gap-1">
          {ACTIONS.map(({ id, label, icon: I }) => (
            <button
              key={id}
              type="button"
              onClick={() => setAction(id)}
              className="press flex flex-col items-center gap-1 rounded-[16px] py-1 text-[10.5px] font-semibold text-ink-2"
            >
              <span className="grid h-10 w-10 place-items-center rounded-full bg-surface text-ink shadow-e1">
                <I size={18} />
              </span>
              {label}
            </button>
          ))}
        </div>
      }
    >
      <div className="space-y-2.5 px-3 pt-2">
        <div className="space-y-1.5">
          <p className="px-1 text-[11px] font-semibold tracking-[0.06em] text-ink-3 uppercase">Template</p>
          <div className="flex gap-1.5">
            {(["modern", "minimal", "thermal"] as const).map((t) => (
              <Choice key={t} active={template === t} onClick={() => pickT(t)}>
                {TEMPLATE_LABEL[t]}
              </Choice>
            ))}
          </div>
        </div>
        <div className="space-y-1.5">
          <p className="px-1 text-[11px] font-semibold tracking-[0.06em] text-ink-3 uppercase">Paper size</p>
          <div className="flex gap-1.5">
            {(["a4", "a5", "58", "80"] as const).map((v) => (
              <Choice key={v} active={paper === v} onClick={() => pickP(v)}>
                {PAPER_LABEL[v]}
              </Choice>
            ))}
          </div>
        </div>
      </div>
      <div className="px-4 py-4">
        <div className="rounded-[20px] bg-surface-3/60 p-3">
          <ReceiptDoc s={s} b={b} template={template} paper={paper} />
        </div>
      </div>
      <div className="px-4 pb-2">
        <Note icon={FileText}>
          Prototype only. PDF creation, Android share sheet, WhatsApp attachment and Bluetooth printing are simulated here. The native Android app will do these with the system APIs.
        </Note>
      </div>
      {action && <ActionSheet kind={action} bill={b} onClose={() => setAction(null)} />}
    </Screen>
  );
}

function ActionSheet({ kind, bill, onClose }: { kind: (typeof ACTIONS)[number]["id"]; bill: Bill; onClose: () => void }) {
  const { s } = useApp();
  const [step, setStep] = useState<"ready" | "busy" | "done" | "error">("ready");
  const run = () => {
    setStep("busy");
    window.setTimeout(() => setStep(kind === "print" && !s.printer.connected ? "error" : "done"), 900);
  };
  const label = ACTIONS.find((a) => a.id === kind)!.label;
  const text = [
    `*${s.store.name}*`,
    `Bill ${bill.no} · ${bill.date}, ${bill.time}`,
    ...bill.items.map((l) => `${l.name} ${fmtQty(l.qty, l.unit, l.customUnit).replace("× ", "x")} – ${inr(lineTotal(l))}`),
    bill.discount ? `Discount – ${inr(bill.discount)}` : "",
    `*Total ${inr(bill.total, true)}*`,
    `${methodLabel(bill)} · ${STATUS_META[bill.status].short}`,
    s.showReceiptFooter ? s.thanks : "",
  ]
    .filter(Boolean)
    .join("\n");
  return (
    <Sheet title={label} sub={`${bill.no} · ${inr(bill.total)}`} onClose={onClose}
      footer={
        step === "done" ? <Btn size="lg" full icon={Check} onClick={onClose}>Done</Btn>
          : step === "error" ? <Btn size="lg" full icon={RotateCcw} onClick={run}>Retry</Btn>
            : step === "busy" ? <Btn size="lg" full disabled>Working…</Btn>
              : <Btn size="lg" full onClick={run}>{kind === "print" ? "Print" : kind === "whatsapp" ? "Open WhatsApp" : label}</Btn>
      }
    >
      {kind === "save" && (
        <div className="space-y-3">
          <div className="rounded-[20px] bg-surface p-4 shadow-e1">
            <p className="text-[12px] text-ink-3">File name</p>
            <p className="text-[14px] font-semibold">{bill.no}.pdf</p>
            <p className="mt-2 text-[12px] text-ink-3">Folder</p>
            <p className="text-[14px] font-semibold">Downloads / {s.store.name.replace(/\s/g, "")}</p>
            <p className="mt-2 text-[12px] text-ink-3">Paper · template</p>
            <p className="text-[14px] font-semibold">{PAPER_LABEL[s.paper]} · {TEMPLATE_LABEL[s.receiptTemplate]}</p>
          </div>
          <StateLine step={step} done="PDF saved to Downloads (simulated)." busy="Writing PDF…" />
        </div>
      )}
      {kind === "sharePdf" && (
        <div className="space-y-3">
          <div className="rounded-[20px] bg-surface p-3 shadow-e1">
            <p className="mb-2 text-[12px] font-semibold text-ink-3">Android share sheet · PDF attachment</p>
            <div className="grid grid-cols-4 gap-2">
              {[{ l: "WhatsApp", c: "#25D366", i: MessageCircle }, { l: "Gmail", c: "#EA4335", i: FileText }, { l: "Drive", c: "#1FA463", i: Download }, { l: "Files", c: "#4F7FE0", i: Share2 }].map(({ l, c, i: I }) => (
                <button key={l} type="button" onClick={run} className="flex flex-col items-center gap-1 text-[10.5px] font-medium text-ink-2">
                  <span className="grid h-11 w-11 place-items-center rounded-full text-white" style={{ background: c }}><I size={18} /></span>
                  {l}
                </button>
              ))}
            </div>
          </div>
          <StateLine step={step} done="Share sheet opened (simulated)." busy="Preparing PDF…" />
        </div>
      )}
      {kind === "whatsapp" && (
        <div className="space-y-3">
          <div className="rounded-[20px] bg-[#E7DED3] p-3">
            <div className="ml-auto max-w-[90%] rounded-[14px] rounded-tr-[3px] bg-[#D9FDD3] px-3 py-2 text-[11.5px] leading-snug whitespace-pre-line text-[#111b21]">{text}</div>
          </div>
          <p className="text-[12px] text-ink-3">{bill.phone ? `To +91 ${bill.phone}. ` : ""}The PDF is not attached in this prototype. No message is sent automatically.</p>
          <StateLine step={step} done="WhatsApp chat opened (simulated)." busy="Preparing message…" />
        </div>
      )}
      {kind === "print" && (
        <div className="space-y-3">
          <div className="rounded-[20px] bg-surface p-4 shadow-e1">
            <div className="flex items-center justify-between">
              <div>
                <p className="text-[14px] font-semibold">{s.printer.name}</p>
                <p className="text-[12px] text-ink-3">{s.printer.connected ? "Ready · Bluetooth" : "Not connected"}</p>
              </div>
              <Chip tone={s.printer.connected ? "green" : "amber"}>{s.printer.connected ? "Ready" : "Offline"}</Chip>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-2">
            {(["58", "80"] as const).map((v) => (
              <div key={v} className={cx("rounded-[18px] p-3 text-center text-[13px] font-semibold", s.paper === v ? "bg-primary-soft text-on-primary-soft" : "bg-surface-2 text-ink-2")}>
                {v} mm paper
              </div>
            ))}
          </div>
          <StateLine step={step} done="Print job sent (simulated)." busy="Printing receipt…" />
        </div>
      )}
      {kind === "shareText" && (
        <div className="space-y-3">
          <div className="rounded-[20px] bg-surface p-3 shadow-e1">
            <p className="text-[11px] font-bold tracking-wider text-ink-3 uppercase">Plain text receipt</p>
            <pre className="mt-2 max-h-56 overflow-auto font-mono text-[11px] leading-relaxed whitespace-pre-wrap">{text}</pre>
          </div>
          <Btn variant="outline" full icon={Copy} onClick={() => (setStep("done"), navigator.clipboard?.writeText(text).catch(() => {}))}>
            Copy text
          </Btn>
          <StateLine step={step} done="Text copied (simulated)." busy="Copying…" />
        </div>
      )}
    </Sheet>
  );
}

function StateLine({ step, done, busy }: { step: "ready" | "busy" | "done" | "error"; done: string; busy: string }) {
  if (step === "ready") return <p className="px-1 text-[11.5px] text-ink-3">This action is simulated in the UI prototype.</p>;
  if (step === "busy") return <p className="px-1 text-[12.5px] font-semibold text-primary">{busy}</p>;
  if (step === "error") return <p className="px-1 text-[12.5px] font-semibold text-danger">Printer not connected. Connect a Bluetooth printer in Settings.</p>;
  return (
    <p className="flex items-center gap-2 px-1 text-[12.5px] font-semibold text-primary">
      <Check size={16} /> {done}
    </p>
  );
}

/* ---------------- signature ---------------- */

export function SignatureScreen() {
  const { s, set, nav } = useApp();
  const [strokes, setStrokes] = useState<number[][][]>([]);
  const [current, setCurrent] = useState<number[][]>([]);
  const drawing = useRef(false);
  const svg = useRef<SVGSVGElement>(null);

  const point = (e: React.PointerEvent) => {
    const r = svg.current!.getBoundingClientRect();
    return [((e.clientX - r.left) / r.width) * 600, ((e.clientY - r.top) / r.height) * 240];
  };
  const down = (e: React.PointerEvent) => {
    drawing.current = true;
    (e.target as Element).setPointerCapture?.(e.pointerId);
    setCurrent([point(e)]);
  };
  const move = (e: React.PointerEvent) => {
    if (!drawing.current) return;
    setCurrent((c) => [...c, point(e)]);
  };
  const up = () => {
    if (!drawing.current) return;
    drawing.current = false;
    if (current.length > 1) setStrokes((s2) => [...s2, current]);
    setCurrent([]);
  };
  const path = (pts: number[][]) =>
    pts.length < 2 ? "" : pts.map(([x, y], i) => `${i ? "L" : "M"}${x.toFixed(1)},${y.toFixed(1)}`).join(" ");
  const save = () => {
    const all = [...strokes, ...(current.length > 1 ? [current] : [])];
    if (!all.length) return;
    const data = `data:image/svg+xml;utf8,${encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 240"><g fill="none" stroke="#1d211c" stroke-width="4" stroke-linecap="round" stroke-linejoin="round">${all.map((p) => `<path d="${path(p)}"/>`).join("")}</g></svg>`,
    )}`;
    set((x) => ({ ...x, signature: { kind: "image", src: data, style: "flat" }, showSignature: true }));
    nav.pop();
    nav.toast("Signature saved · shown under the status stamp");
  };
  return (
    <Screen
      header={<TopBar title="Signature" sub="Optional · paid receipts only by default" onBack={nav.pop} />}
      footer={
        <div className="flex gap-2">
          <Btn variant="outline" size="lg" icon={Trash2} onClick={() => setStrokes([])}>
            Clear
          </Btn>
          <Btn size="lg" full icon={Check} disabled={!strokes.length && current.length < 2} onClick={save}>
            Save signature
          </Btn>
        </div>
      }
    >
      <div className="space-y-4 px-4 pt-4">
        <p className="text-[13px] text-ink-2">Draw with a finger inside the box. This image is stored on this phone.</p>
        <div className="rounded-[24px] bg-white p-2 shadow-e1">
          <svg
            ref={svg}
            viewBox="0 0 600 240"
            className="h-[240px] w-full touch-none rounded-[18px] bg-[linear-gradient(#f7f8f5_1px,transparent_1px),linear-gradient(90deg,#f7f8f5_1px,transparent_1px)] bg-[size:32px_32px]"
            onPointerDown={down}
            onPointerMove={move}
            onPointerUp={up}
            onPointerLeave={up}
            role="img"
            aria-label="Signature drawing area"
          >
            <line x1="60" y1="200" x2="540" y2="200" stroke="#dce1d7" strokeWidth="2" strokeDasharray="8 8" />
            {[...strokes, current].filter((p) => p.length > 1).map((p, i) => (
              <path key={i} d={path(p)} fill="none" stroke="#1d211c" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
            ))}
          </svg>
        </div>
        <div className="flex gap-2">
          <Btn variant="outline" size="sm" icon={RotateCcw} disabled={!strokes.length} onClick={() => setStrokes((x) => x.slice(0, -1))}>
            Undo
          </Btn>
          <Btn variant="outline" size="sm" icon={Trash2} disabled={!strokes.length} onClick={() => setStrokes([])}>
            Clear all
          </Btn>
          <span className="flex-1" />
          <span className="tnum self-center text-[11.5px] text-ink-3">{strokes.length} strokes</span>
        </div>
        {s.signature && (
          <div className="rounded-[22px] bg-surface p-3 shadow-e1">
            <p className="mb-2 text-[11px] font-bold tracking-wider text-ink-3 uppercase">Current signature</p>
            <img src={s.signature.kind === "image" ? s.signature.src : DEMO_SIGNATURE} alt="Saved signature" className="h-16 object-contain" />
            <div className="mt-2 flex flex-wrap items-center gap-2">
              <Btn variant="outline" size="sm" icon={Upload} onClick={() => set((x) => ({ ...x, signature: { kind: "image", src: DEMO_SIGNATURE, style: "flat" }, showSignature: true }))}>
                Upload image instead
              </Btn>
              <Btn variant="dangerTonal" size="sm" icon={Trash2} onClick={() => set((x) => ({ ...x, signature: null, showSignature: false }))}>
                Remove
              </Btn>
            </div>
          </div>
        )}
        <Note icon={ImageIcon}>Add a signature image from your gallery, or draw one here. It appears directly under the payment status stamp on paid receipts.</Note>
      </div>
    </Screen>
  );
}

export const screens = { receipt: ReceiptScreen, signature: SignatureScreen };

