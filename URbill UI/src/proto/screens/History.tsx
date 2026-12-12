import { useState } from "react";
import {
  Archive,
  ArrowDownUp,
  Ban,
  Banknote,
  BookOpen,
  CalendarDays,
  Check,
  Clock,
  CreditCard,
  Download,
  FileDown,
  FileUp,
  ListChecks,
  MessageCircle,
  MoreVertical,
  Printer,
  ReceiptText,
  RotateCcw,
  Share2,
  SlidersHorizontal,
  Smartphone,
  CircleCheck,
} from "lucide-react";
import { inr, type Bill } from "../data";
import { useApp } from "../state";
import {
  Btn,
  Chip,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  Radio,
  Screen,
  SearchField,
  Sheet,
  SwipeRow,
  TopBar,
  cx,
  STATUS_H,
} from "../ui";
import { ReceiptDoc } from "./Receipts";

const MI = { cash: Banknote, upi: Smartphone, credit: Clock, custom: CreditCard };
const MBG = { cash: "var(--p-mint)", upi: "var(--p-blue)", credit: "var(--p-peach)", custom: "var(--p-lavender)" };
const methodName = (b: Bill) => (b.method === "custom" ? b.methodName || "Custom payment" : b.method.toUpperCase());
export const statusChip = (b: Bill) =>
  b.status === "paid" ? (
    <Chip tone="green">Paid</Chip>
  ) : b.status === "unpaid" ? (
    <Chip tone="amber">Unpaid</Chip>
  ) : b.status === "partial" ? (
    <Chip tone="blue">Part paid</Chip>
  ) : b.status === "pending" ? (
    <Chip tone="amber">Pending</Chip>
  ) : b.status === "refunded" ? (
    <Chip tone="red">Refunded</Chip>
  ) : b.status === "failed" ? (
    <Chip tone="red">Failed</Chip>
  ) : (
    <Chip>Cancelled</Chip>
  );

const FILTERS = [
  ["all", "All bills"],
  ["paid", "Paid"],
  ["unpaid", "Unpaid"],
  ["cash", "Cash"],
  ["upi", "UPI"],
  ["credit", "Credit"],
  ["custom", "Other"],
] as const;

function HistoryTab() {
  const { s, set, nav } = useApp();
  const [q, setQ] = useState("");
  const [selMode, setSelMode] = useState(false);
  const [selected, setSelected] = useState<string[]>([]);
  const f = s.histFilter;
  const active = s.bills.filter((b) => !b.archived);
  const list = active
    .filter((b) => {
      const okQ =
        !q ||
        b.no.toLowerCase().includes(q.toLowerCase()) ||
        b.customer?.toLowerCase().includes(q.toLowerCase()) ||
        (b.phone ?? "").includes(q.trim());
      const okF = f === "all" || f === "range" || b.status === f || b.method === f;
      const okR = f !== "range" || b.dayOffset <= 6;
      return okQ && okF && okR;
    })
    .sort((a, b) =>
      s.histSort === "high" ? b.total - a.total : s.histSort === "low" ? a.total - b.total : s.histSort === "old" ? b.dayOffset - a.dayOffset : a.dayOffset - b.dayOffset,
    );
  const groups = list.reduce<Record<string, Bill[]>>((a, b) => ((a[b.date] ??= []).push(b), a), {});
  const todayTotal = active
    .filter((b) => b.dayOffset === 0 && b.status !== "cancelled" && b.status !== "refunded")
    .reduce((a, b) => a + b.total, 0);
  const due = active.filter((b) => b.status === "unpaid" || b.status === "partial").reduce((a, b) => a + b.total - (b.paid ?? 0), 0);
  const archive = (no: string) => {
    const bill = s.bills.find((b) => b.no === no);
    if (!bill) return;
    set((x) => ({ ...x, bills: x.bills.map((k) => (k.no === no ? { ...k, archived: true } : k)) }));
    nav.toast(`${no} archived`, "Undo", () => set((x) => ({ ...x, bills: x.bills.map((k) => (k.no === no ? { ...k, archived: false } : k)), snack: null })));
  };
  const archiveSelected = () => {
    if (!selected.length) return;
    const nos = selected;
    set((x) => ({ ...x, bills: x.bills.map((k) => (nos.includes(k.no) ? { ...k, archived: true } : k)) }));
    setSelected([]);
    setSelMode(false);
    nav.toast(`${nos.length} bills archived`, "Undo", () =>
      set((x) => ({ ...x, bills: x.bills.map((k) => (nos.includes(k.no) ? { ...k, archived: false } : k)), snack: null })),
    );
  };
  const toggle = (no: string) => setSelected((x) => (x.includes(no) ? x.filter((k) => k !== no) : [...x, no]));
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 space-y-2.5 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar
          title={selMode ? `${selected.length} selected` : "History"}
          sub={selMode ? "Tap bills to select" : `${active.length} bills · ${s.bills.filter((b) => b.archived).length} archived`}
          actions={
            selMode ? (
              <button type="button" onClick={() => (setSelMode(false), setSelected([]))} className="pr-3 text-[13px] font-semibold text-primary">
                Done
              </button>
            ) : (
              <span className="flex items-center">
                <IconBtn icon={SlidersHorizontal} label="Filters" size={40} onClick={() => nav.sheet("histFilter")} />
                <IconBtn icon={MoreVertical} label="History actions" size={44} onClick={() => nav.sheet("histMenu", { onSelect: () => setSelMode(true) })} />
              </span>
            )
          }
        />
        <div className="px-3">
          <SearchField value={q} onChange={setQ} placeholder="Search bill number or customer" />
        </div>
        <div className="no-scrollbar flex gap-2 overflow-x-auto px-3">
          {FILTERS.map(([k, l]) => (
            <Choice key={k} active={f === k} onClick={() => set((x) => ({ ...x, histFilter: k }))}>
              {l}
            </Choice>
          ))}
          <Choice active={f === "range"} onClick={() => nav.sheet("histFilter", { range: true })}>
            <CalendarDays size={15} /> {f === "range" ? "3–9 Dec" : "Dates"}
          </Choice>
        </div>
      </div>
      <div
        className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-3"
        style={{ paddingBottom: (selMode ? 96 : 0) + (s.barcode.enabled ? 136 : 110) }}
      >
        {!s.bills.length ? (
          <EmptyState
            icon={ReceiptText}
            tone={2}
            title="No bills yet"
            body="Completed and unpaid bills will be listed here with their full receipts."
            action={<Btn onClick={() => nav.tab("billing")}>Start billing</Btn>}
          />
        ) : (
          <>
            <div className="mb-3 grid grid-cols-2 gap-2 pt-1">
              <div className="rounded-[22px] bg-mint px-4 py-3">
                <p className="text-[12px] font-medium text-ink-2">Today</p>
                <p className="tnum text-[19px] font-semibold">{inr(todayTotal)}</p>
              </div>
              <button
                type="button"
                onClick={() => set((x) => ({ ...x, histFilter: "unpaid" }))}
                className="rounded-[22px] bg-peach px-4 py-3 text-left"
              >
                <p className="text-[12px] font-medium text-ink-2">Outstanding credit</p>
                <p className="tnum text-[19px] font-semibold">{inr(due)}</p>
              </button>
            </div>
            {!s.tutorialsSeen.includes("archive") && (
              <button
                type="button"
                onClick={() => set((x) => ({ ...x, tutorial: "archive" }))}
                className="mb-3 flex w-full items-center gap-2 rounded-[18px] bg-info-soft px-3 py-2.5 text-left text-[12px] font-medium text-info"
              >
                <Archive size={16} /> Swipe a bill left to reveal Archive · <b>Show me</b>
              </button>
            )}
            {!list.length && (
              <EmptyState
                compact
                icon={ReceiptText}
                tone={3}
                title="No bills match"
                body="Try another filter or search."
              />
            )}
            {Object.entries(groups).map(([date, bills]) => (
              <section key={date} className="mb-3">
                <h3 className="tnum mb-1.5 flex justify-between px-2 text-[12px] font-semibold tracking-[0.04em] text-ink-3 uppercase">
                  <span>{date}</span>
                  <span>
                    {inr(
                      bills
                        .filter((b) => b.status !== "cancelled" && b.status !== "refunded")
                        .reduce((a, b) => a + b.total, 0),
                    )}
                  </span>
                </h3>
                <div className="space-y-1.5">
                  {bills.map((b) => {
                    const I = MI[b.method];
                    const on = selected.includes(b.no);
                    return (
                      <SwipeRow
                        key={b.no}
                        className="shadow-e1"
                        actions={[{ label: "Archive", icon: Archive, tone: "primary", onClick: () => archive(b.no) }]}
                      >
                        <div className={cx("flex min-h-[66px] items-center bg-surface", on && "bg-primary-soft/40")}>
                          {selMode && (
                            <button
                              type="button"
                              onClick={() => toggle(b.no)}
                              aria-label={`Select ${b.no}`}
                              className="ml-3 grid h-6 w-6 shrink-0 place-items-center rounded-full border-2 border-ink-3"
                            >
                              {on && <span className="grid h-full w-full place-items-center rounded-full bg-primary text-on-primary"><Check size={14} strokeWidth={3} /></span>}
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => (selMode ? toggle(b.no) : nav.push("billDetail", { no: b.no }))}
                            className="flex min-w-0 flex-1 items-center gap-3 px-3 py-2.5 text-left"
                          >
                            <span className="grid h-11 w-11 shrink-0 place-items-center rounded-full" style={{ background: MBG[b.method] }}>
                              <I size={19} />
                            </span>
                            <span className="min-w-0 flex-1">
                              <span className="block truncate text-[14.5px] font-medium">{b.customer || `Bill ${b.no}`}</span>
                              <span className="tnum block truncate text-[12px] text-ink-3">
                                {b.no} · {b.time} · {methodName(b)}
                                {b.demo ? " · Demo" : ""}
                              </span>
                              {(b.status === "unpaid" || b.status === "partial") && (
                                <span className="tnum mt-0.5 block text-[11.5px] font-medium text-warn">
                                  {inr(b.total - (b.paid ?? 0))} outstanding
                                </span>
                              )}
                            </span>
                            <span className="flex flex-col items-end gap-1">
                              <span
                                className={cx(
                                  "tnum text-[15px] font-semibold",
                                  (b.status === "cancelled" || b.status === "refunded") && "text-ink-3 line-through",
                                )}
                              >
                                {inr(b.total)}
                              </span>
                              {statusChip(b)}
                            </span>
                          </button>
                          {!selMode && (
                            <IconBtn icon={MoreVertical} label={`Actions for ${b.no}`} size={38} onClick={() => nav.sheet("billRow", { no: b.no })} />
                          )}
                        </div>
                      </SwipeRow>
                    );
                  })}
                </div>
              </section>
            ))}
            <p className="px-2 py-3 text-center text-[11.5px] text-ink-3">
              Swipe a bill left to archive it. Use the ⋮ menu for Import, Export, Sort and Quick Guide.
            </p>
          </>
        )}
      </div>
      {selMode && (
        <div className="absolute inset-x-4 z-20 flex gap-2" style={{ bottom: 92 + (s.barcode.enabled ? 22 : 0) }}>
          <Btn variant="outline" full onClick={() => nav.push("histExport")} disabled={!selected.length}>
            Export selected
          </Btn>
          <Btn full icon={Archive} disabled={!selected.length} onClick={archiveSelected}>
            Archive {selected.length ? `(${selected.length})` : ""}
          </Btn>
        </div>
      )}
    </div>
  );
}

function HistFilter({ p }: { p?: { range?: boolean } }) {
  const { s, set } = useApp();
  const [f, setF] = useState(p?.range ? "range" : s.histFilter);
  const [preset, setPreset] = useState("7d");
  return (
    <Sheet
      title="Filter bills"
      footer={
        <div className="flex gap-2">
          <Btn
            variant="outline"
            size="lg"
            onClick={() => set((x) => ({ ...x, histFilter: "all", sheet: null }))}
          >
            Reset
          </Btn>
          <Btn
            size="lg"
            className="flex-1"
            onClick={() => set((x) => ({ ...x, histFilter: f, sheet: null }))}
          >
            Show bills
          </Btn>
        </div>
      }
    >
      <p className="mb-1 px-1 text-[13px] font-semibold text-ink-2">Status & payment</p>
      <div className="mb-4 flex flex-wrap gap-2">
        {FILTERS.map(([k, l]) => (
          <Choice key={k} active={f === k} onClick={() => setF(k)}>
            {l}
          </Choice>
        ))}
      </div>
      <p className="mb-1 px-1 text-[13px] font-semibold text-ink-2">Date</p>
      <div className="rounded-[22px] bg-surface px-4 shadow-e1">
        {[
          ["today", "Today"],
          ["yday", "Yesterday"],
          ["7d", "Last 7 days"],
          ["month", "This month"],
          ["custom", "Custom range"],
        ].map(([k, l]) => (
          <Radio
            key={k}
            on={f === "range" && preset === k}
            onChange={() => (setPreset(k), setF("range"))}
            label={l}
          />
        ))}
      </div>
      {f === "range" && preset === "custom" && (
        <div className="anim-fade mt-3 grid grid-cols-2 gap-3">
          <Field label="From" value="03 Dec 2025" icon={CalendarDays} />
          <Field label="To" value="09 Dec 2025" icon={CalendarDays} />
        </div>
      )}
    </Sheet>
  );
}

function HistMenu({ p }: { p?: { onSelect?: () => void } }) {
  const { set, nav } = useApp();
  return (
    <Sheet title="History actions" sub="Manage bills and records">
      <div className="overflow-hidden rounded-[22px] bg-surface shadow-e1">
        {[
          { icon: FileUp, label: "Import History", sub: "JSON, CSV or XLSX", on: () => nav.push("histImport") },
          { icon: FileDown, label: "Export History", sub: "JSON, CSV, XLSX, PDF report or ZIP", on: () => nav.push("histExport") },
          { icon: ArrowDownUp, label: "Sort", sub: "Newest, oldest, highest or lowest amount", on: () => nav.sheet("histSort") },
          { icon: ListChecks, label: "Select Multiple", sub: "Archive or export many bills", on: () => { nav.closeSheet(); p?.onSelect?.(); } },
          { icon: BookOpen, label: "Quick Guide", sub: "Swipe, archive and unarchive", on: () => set((x) => ({ ...x, sheet: null, tutorial: "archive" })) },
        ].map(({ icon: I, label, sub, on }) => (
          <button
            key={label}
            type="button"
            onClick={on}
            className="flex min-h-[64px] w-full items-center gap-3 px-4 py-2.5 text-left [&+&]:border-t [&+&]:border-line/60"
          >
            <span className="grid h-10 w-10 shrink-0 place-items-center rounded-full bg-surface-2">
              <I size={18} />
            </span>
            <span className="min-w-0 flex-1">
              <span className="block text-[14.5px] font-medium">{label}</span>
              <span className="block text-[12px] text-ink-3">{sub}</span>
            </span>
          </button>
        ))}
      </div>
      <p className="mt-3 px-2 text-[12px] leading-snug text-ink-3">Archived bills are kept for statistics and can be restored from Settings → Data & Storage → Archived Bills.</p>
    </Sheet>
  );
}

function HistSort() {
  const { s, set, nav } = useApp();
  const opts = [
    ["new", "Newest first"],
    ["old", "Oldest first"],
    ["high", "Highest amount"],
    ["low", "Lowest amount"],
  ] as const;
  return (
    <Sheet title="Sort bills" sub="Grouping by date stays the same">
      <div className="rounded-[22px] bg-surface px-4 shadow-e1">
        {opts.map(([k, l]) => (
          <button
            key={k}
            type="button"
            onClick={() => set((x) => ({ ...x, histSort: k, sheet: null }))}
            className="flex min-h-[52px] w-full items-center justify-between border-b border-line/60 text-left text-[14px] last:border-0"
          >
            <span className={s.histSort === k ? "font-semibold text-primary" : "text-ink"}>{l}</span>
            {s.histSort === k && <Check size={19} className="text-primary" />}
          </button>
        ))}
      </div>
      <p className="mt-2 px-2 text-[11.5px] text-ink-3">{s.bills.filter((b) => !b.archived).length} active bills · {s.bills.filter((b) => b.archived).length} archived</p>
    </Sheet>
  );
}

function BillRow({ p }: { p: { no: string } }) {
  const { s, set, nav } = useApp();
  const bill = s.bills.find((b) => b.no === p.no);
  if (!bill) return null;
  const archive = () => {
    set((x) => ({ ...x, bills: x.bills.map((k) => (k.no === p.no ? { ...k, archived: true } : k)), sheet: null }));
    nav.toast(`${p.no} archived`, "Undo", () => set((x) => ({ ...x, bills: x.bills.map((k) => (k.no === p.no ? { ...k, archived: false } : k)), snack: null })));
  };
  return (
    <Sheet
      title={p.no}
      sub={`${bill.date}, ${bill.time} · ${inr(bill.total)}`}
      footer={<Btn variant="outline" size="lg" full onClick={nav.closeSheet}>Cancel</Btn>}
    >
      <div className="space-y-2">
        <Btn size="lg" full icon={ReceiptText} onClick={() => nav.push("billDetail", { no: p.no })}>
          Open bill
        </Btn>
        <Btn variant="tonal" size="lg" full icon={Archive} onClick={archive}>
          Archive bill
        </Btn>
        <p className="px-1 text-[12px] leading-snug text-ink-3">Archiving hides the bill from daily History. It stays in financial statistics and can be unarchived later.</p>
      </div>
    </Sheet>
  );
}

function BillDetail({ p }: { p?: { no?: string } }) {
  const { s, nav } = useApp();
  const b = s.bills.find((x) => x.no === p?.no) ?? s.bills[0];
  const closed = b.status === "cancelled" || b.status === "refunded";
  return (
    <Screen
      header={
        <TopBar
          title={`Bill ${b.no}`}
          sub={`${b.date}, ${b.time}`}
          onBack={nav.pop}
          actions={<span className="pr-2">{statusChip(b)}</span>}
        />
      }
    >
      <div className="space-y-4 px-4 pt-3 pb-6">
        {closed && (
          <Note tone="red" icon={b.status === "refunded" ? RotateCcw : Ban}>
            <b>{b.status === "refunded" ? "Refunded" : "Cancelled"} on 8 Dec, 6:02 PM.</b> Kept in
            History for your records and excluded from sales totals.
          </Note>
        )}
        {(b.status === "unpaid" || b.status === "partial") && (
          <div className="space-y-2">
            <div className="flex items-center gap-3 rounded-[22px] bg-warn-soft p-3 text-warn">
              <Clock size={20} />
              <div className="flex-1">
                <p className="text-[13px] font-medium">{inr(b.total - (b.paid ?? 0))} outstanding</p>
                <p className="text-[11px] opacity-80">{inr(b.paid ?? 0)} paid of {inr(b.total)}</p>
              </div>
              <Btn size="sm" icon={CircleCheck} onClick={() => nav.dialog("markPaid", { no: b.no })}>
                Settle
              </Btn>
            </div>
            <div className="rounded-[18px] bg-surface p-3 shadow-e1">
              <p className="mb-1.5 text-[11px] font-semibold tracking-wide text-ink-3 uppercase">Payment history</p>
              <div className="flex items-start gap-2 text-[12px]">
                <span className="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-primary" />
                <div className="flex-1">
                  <p className="font-medium">Bill {b.no} recorded · {b.date}, {b.time}</p>
                  <p className="text-ink-3">Credit ({methodName(b)}) · {inr(b.total)}</p>
                </div>
              </div>
              {(b.paid ?? 0) > 0 && (
                <div className="mt-1.5 flex items-start gap-2 text-[12px]">
                  <span className="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-primary" />
                  <div className="flex-1">
                    <p className="font-medium">Payment received · {inr(b.paid ?? 0)}</p>
                    <p className="text-ink-3">Recorded by the shopkeeper</p>
                  </div>
                </div>
              )}
            </div>
          </div>
        )}
        <ReceiptDoc s={s} b={b} template={s.receiptTemplate} paper={s.paper} compact />
        <div className="grid grid-cols-5 gap-1">
          {[
            { i: ReceiptText, l: "Receipt", on: () => nav.push("receipt", { no: b.no }) },
            { i: Download, l: "Save PDF", on: () => nav.toast(`${b.no}.pdf saved (prototype)`) },
            { i: FileDown, l: "Share PDF", on: () => nav.toast("Android share sheet would open (prototype)") },
            { i: MessageCircle, l: "WhatsApp", on: () => nav.sheet("share", { no: b.no, mode: "whatsapp" }) },
            {
              i: Printer,
              l: "Print",
              on: () =>
                s.printer.connected ? nav.toast(`Printing ${b.no}… (simulated)`) : nav.dialog("printerOff"),
            },
          ].map(({ i: I, l, on }) => (
            <button
              key={l}
              type="button"
              onClick={on}
              className="press flex flex-col items-center gap-1.5 py-1 text-[12px] font-semibold text-ink-2"
            >
              <span className="grid h-12 w-12 place-items-center rounded-full bg-surface text-ink shadow-e1">
                <I size={20} />
              </span>
              {l}
            </button>
          ))}
        </div>
        {!closed && (
          <div className="mt-2 rounded-[24px] border border-danger/25 p-3">
            <p className="mb-2 px-1 text-[12px] font-bold tracking-[0.05em] text-danger uppercase">
              Corrections
            </p>
            <div className="grid grid-cols-2 gap-2">
              <Btn
                variant="dangerTonal"
                icon={Ban}
                onClick={() => nav.dialog("billVoid", { no: b.no, kind: "cancel" })}
              >
                Cancel bill
              </Btn>
              <Btn
                variant="dangerTonal"
                icon={RotateCcw}
                disabled={b.status !== "paid"}
                onClick={() => nav.dialog("billVoid", { no: b.no, kind: "refund" })}
              >
                Refund
              </Btn>
            </div>
          </div>
        )}
      </div>
    </Screen>
  );
}

function BillVoid({ p }: { p: { no: string; kind: "cancel" | "refund" } }) {
  const { s, set, nav } = useApp();
  const b = s.bills.find((x) => x.no === p.no) ?? s.bills[0];
  const [reason, setReason] = useState("");
  const refund = p.kind === "refund";
  return (
    <Dialog
      icon={refund ? RotateCcw : Ban}
      tone="danger"
      title={refund ? `Refund ${inr(b.total)}?` : `Cancel bill ${b.no}?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Keep bill
          </Btn>
          <Btn
            variant="danger"
            onClick={() => {
              set((x) => ({
                ...x,
                bills: x.bills.map((k) =>
                  k.no === b.no ? { ...k, status: refund ? "refunded" : "cancelled" } : k,
                ),
                dialog: null,
              }));
              nav.toast(
                refund ? "Marked as refunded · record kept" : "Bill cancelled · record kept",
              );
            }}
          >
            {refund ? "Mark refunded" : "Cancel bill"}
          </Btn>
        </>
      }
    >
      <p>
        {refund
          ? "Return the money to the customer yourself; this only records the refund."
          : "The bill stays in History marked cancelled and is removed from sales totals."}
      </p>
      <div className="mt-3 text-left">
        <Field
          label="Reason"
          optional
          value={reason}
          onChange={setReason}
          placeholder={refund ? "e.g. Item returned" : "e.g. Wrong item billed"}
        />
      </div>
    </Dialog>
  );
}

function MarkPaid({ p }: { p: { no: string } }) {
  const { s, set, nav } = useApp();
  const b = s.bills.find((x) => x.no === p.no) ?? s.bills[0];
  const [m, setM] = useState<"cash" | "upi">("cash");
  const already = b.paid ?? 0;
  const due = Math.max(0, b.total - already);
  const [amt, setAmt] = useState(String(due));
  const n = Number(amt);
  const bad = !(n > 0) || n > due;
  return (
    <Dialog
      icon={CircleCheck}
      tone="primary"
      title={`Settle credit for ${b.no}`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>Cancel</Btn>
          <Btn
            disabled={bad}
            onClick={() => {
              const total = already + n;
              set((x) => ({
                ...x,
                bills: x.bills.map((k) =>
                  k.no === b.no
                    ? { ...k, paid: total, status: total >= b.total ? "paid" : "partial", method: m, ref: undefined }
                    : k,
                ),
                dialog: null,
              }));
              nav.toast(n >= due ? "Credit settled in full" : `Part payment of ${inr(n)} recorded`);
            }}
          >
            {n >= due ? "Settle in full" : "Record part payment"}
          </Btn>
        </>
      }
    >
      <p>{b.customer ? `${b.customer} owes ` : "Outstanding " }<b className="tnum text-ink">{inr(due)}</b>.</p>
      <div className="mt-3 text-left">
        <Field label="Amount received now" prefix="₹" value={amt} onChange={(v) => setAmt(v.replace(/[^0-9.]/g, ""))} inputMode="decimal" error={n > due ? "Cannot be more than the outstanding amount" : ""} />
      </div>
      <div className="mt-3 flex justify-center gap-2">
        <Choice active={m === "cash"} onClick={() => setM("cash")}>Cash</Choice>
        <Choice active={m === "upi"} onClick={() => setM("upi")}>UPI</Choice>
        <Choice active={n >= due} onClick={() => setAmt(String(due))}>Full amount</Choice>
      </div>
      <p className="mt-3 text-[12px] text-ink-3">Recording a payment does not move money. Take the cash or check your UPI app first.</p>
    </Dialog>
  );
}

export const tabs = { history: HistoryTab };
export const screens = { billDetail: BillDetail };
export const sheets = { histFilter: HistFilter, histMenu: HistMenu, histSort: HistSort, billRow: BillRow };
export const dialogs = { billVoid: BillVoid, markPaid: MarkPaid };
