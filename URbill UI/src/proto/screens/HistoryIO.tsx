import { useState } from "react";
import {
  Archive,
  ArrowRight,
  Check,
  CircleCheck,
  FileArchive,
  FileSpreadsheet,
  FileText,
  FolderOpen,
  RotateCcw,
  Trash2,
  TriangleAlert,
  Upload,
} from "lucide-react";
import { inr } from "../data";
import { useApp } from "../state";
import {
  Btn,
  Card,
  Checkbox,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  Progress,
  Screen,
  StatusStamp,
  SwipeRow,
  TopBar,
  cx,
} from "../ui";

/* ---------------- Archived Bills ---------------- */

function Archived() {
  const { s, set, nav } = useApp();
  const [q, setQ] = useState("");
  const archived = s.bills.filter((b) => b.archived && (!q || b.no.toLowerCase().includes(q.toLowerCase()) || (b.customer ?? "").toLowerCase().includes(q.toLowerCase())));
  const total = archived.filter((b) => b.status !== "cancelled").reduce((a, b) => a + b.total, 0);
  const restore = (no: string) => {
    set((x) => ({ ...x, bills: x.bills.map((k) => (k.no === no ? { ...k, archived: false } : k)) }));
    nav.toast(`${no} unarchived · back in History`);
  };
  return (
    <Screen header={<TopBar title="Archived Bills" sub={`${archived.length} bills · included in statistics`} onBack={nav.pop} />}>
      <div className="space-y-3 px-3 pt-3">
        <Field label="Search archived bills" value={q} onChange={setQ} placeholder="Bill number or customer" />
        <Note icon={Archive}>
          Archived bills do not appear in daily History. They stay inside sales, discount and payment statistics. Swipe a row for Unarchive or Delete.
        </Note>
        <div className="rounded-[22px] bg-surface px-4 py-3 shadow-e1">
          <p className="text-[12px] text-ink-3">Value of archived bills</p>
          <p className="tnum text-[20px] font-semibold">{inr(total)}</p>
        </div>
        {!archived.length ? (
          <EmptyState icon={Archive} tone={1} title="No archived bills" body="Swipe a bill in History and tap Archive. It will wait here." action={<Btn variant="tonal" onClick={() => nav.tab("history")}>Open History</Btn>} />
        ) : (
          <div className="space-y-2 pb-6">
            {archived.map((b) => (
              <SwipeRow
                key={b.no}
                className="shadow-e1"
                actions={[
                  { label: "Unarchive", icon: RotateCcw, tone: "primary", onClick: () => restore(b.no) },
                  { label: "Delete", icon: Trash2, tone: "danger", onClick: () => nav.dialog("archivedDelete", { no: b.no }) },
                ]}
              >
                <div className="flex min-h-[68px] items-center bg-surface px-3 py-2.5">
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[14.5px] font-medium">{b.customer || `Bill ${b.no}`}</span>
                    <span className="tnum block text-[12px] text-ink-3">{b.no} · {b.date} · {b.method.toUpperCase()}</span>
                  </span>
                  <span className="flex flex-col items-end gap-1">
                    <span className="tnum text-[15px] font-semibold">{inr(b.total)}</span>
                    <StatusStamp status={b.status} size="sm" />
                  </span>
                </div>
              </SwipeRow>
            ))}
            <p className="px-2 py-2 text-center text-[11.5px] text-ink-3">Swipe left to see Unarchive and Delete. A tap alone never changes a bill.</p>
          </div>
        )}
      </div>
    </Screen>
  );
}

function ArchivedDelete({ p }: { p: { no: string } }) {
  const { s, set, nav } = useApp();
  const bill = s.bills.find((b) => b.no === p.no);
  const [understood, setUnderstood] = useState(false);
  if (!bill) return null;
  const unsettled = bill.status === "unpaid" || bill.status === "partial";
  const unlock = !unsettled || understood;
  return (
    <Dialog
      icon={TriangleAlert}
      tone="danger"
      title={`Delete ${p.no} permanently?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>Cancel</Btn>
          <Btn
            variant="danger"
            disabled={!unlock}
            onClick={() => {
              set((x) => ({ ...x, bills: x.bills.filter((k) => k.no !== p.no), dialog: null }));
              nav.toast(`${p.no} deleted permanently`);
            }}
          >
            Delete permanently
          </Btn>
        </>
      }
    >
      This removes the bill and its receipt from this phone. It cannot be undone.
      {unsettled && (
        <div className="mt-3 rounded-[16px] bg-warn-soft p-3 text-left text-[12.5px] text-warn">
          <b>This bill is not fully settled.</b> {inr(bill.total - (bill.paid ?? 0))} is still outstanding. Delete it only after you settle the amount outside the app.
          <div className="mt-2">
            <Checkbox on={understood} onChange={setUnderstood} label="I understand and want to delete it" />
          </div>
        </div>
      )}
    </Dialog>
  );
}

/* ---------------- Export ---------------- */

const EXPORT_FORMATS = [
  { id: "json", label: "JSON", sub: "Complete data with every field", icon: FileText },
  { id: "csv", label: "CSV", sub: "One row per bill, opens in any sheet app", icon: FileSpreadsheet },
  { id: "xlsx", label: "XLSX", sub: "Excel workbook with a totals sheet", icon: FileSpreadsheet },
  { id: "pdf", label: "PDF report", sub: "One summary document", icon: FileText },
  { id: "zip", label: "ZIP of receipts", sub: "One white PDF receipt per bill", icon: FileArchive },
] as const;

function HistExport() {
  const { s, nav } = useApp();
  const [fmt, setFmt] = useState<(typeof EXPORT_FORMATS)[number]["id"]>("pdf");
  const [range, setRange] = useState("month");
  const [includeArchived, setIncludeArchived] = useState(true);
  const [step, setStep] = useState<"form" | "busy" | "done">("form");
  const [progress, setProgress] = useState(0);
  const bills = s.bills.filter((b) => includeArchived || !b.archived);
  const name = `URbill_${s.store.name.replace(/\s/g, "")}_${new Date().toISOString().slice(0, 10)}.${fmt === "pdf" ? "pdf" : fmt === "zip" ? "zip" : fmt}`;
  const run = () => {
    setStep("busy");
    setProgress(10);
    const t = window.setInterval(() => {
      setProgress((v) => {
        if (v >= 100) {
          window.clearInterval(t);
          setStep("done");
          return 100;
        }
        return v + 18;
      });
    }, 220);
  };
  if (step === "done")
    return (
      <Screen header={<TopBar title="Export ready" onBack={nav.pop} />} footer={<Btn size="lg" full icon={RotateCcw} onClick={() => setStep("form")}>Export again</Btn>}>
        <div className="space-y-4 px-4 pt-6">
          <div className="flex flex-col items-center text-center">
            <span className="grid h-20 w-20 place-items-center rounded-full bg-primary-soft text-primary">
              <CircleCheck size={38} />
            </span>
            <h2 className="mt-3 text-[19px] font-semibold">Export finished</h2>
            <p className="mt-1 max-w-[280px] text-[13px] text-ink-2">This is a prototype simulation. No file was written to disk.</p>
          </div>
          <Card className="space-y-2">
            <Row label="File" value={name} />
            <Row label="Bills" value={String(bills.length)} />
            <Row label="Archived included" value={includeArchived ? "Yes" : "No"} />
            <Row label="Range" value={range === "month" ? "This month" : range === "week" ? "This week" : range === "today" ? "Today" : "All time"} />
            <Row label="Size" value="248 KB (mock)" />
          </Card>
          <Btn variant="tonal" full icon={FileArchive} onClick={() => nav.toast("Prototype only: Android share sheet would open here")}>
            Open share sheet
          </Btn>
        </div>
      </Screen>
    );
  return (
    <Screen
      header={<TopBar title="Export History" sub="Choose a file format" onBack={nav.pop} />}
      footer={
        step === "busy" ? (
          <div className="space-y-2">
            <div className="tnum flex justify-between text-[12.5px] font-semibold"><span>Preparing export…</span><span>{progress}%</span></div>
            <Progress value={progress} />
          </div>
        ) : (
          <Btn size="lg" full icon={Upload} onClick={run}>Export {bills.length} bills</Btn>
        )
      }
    >
      <div className="space-y-4 px-4 pt-3">
        <div className="grid grid-cols-2 gap-2">
          {EXPORT_FORMATS.map(({ id, label, sub, icon: I }) => {
            const on = fmt === id;
            return (
              <button key={id} type="button" onClick={() => setFmt(id)} className={cx("press rounded-[22px] bg-surface p-3 text-left shadow-e1", on && "ring-[2.5px] ring-primary")}>
                <span className={cx("grid h-10 w-10 place-items-center rounded-full", on ? "bg-primary text-on-primary" : "bg-surface-2")}><I size={18} /></span>
                <span className="mt-2 block text-[14px] font-medium">{label}</span>
                <span className="block text-[11.5px] leading-snug text-ink-3">{sub}</span>
                {on && <Check size={16} className="mt-1 text-primary" />}
              </button>
            );
          })}
        </div>
        <div>
          <p className="mb-2 px-1 text-[12px] font-semibold tracking-[0.05em] text-ink-3 uppercase">Date range</p>
          <div className="flex flex-wrap gap-2">
            {[["today", "Today"], ["week", "This week"], ["month", "This month"], ["all", "All time"]].map(([k, l]) => (
              <Choice key={k} active={range === k} onClick={() => setRange(k)}>{l}</Choice>
            ))}
          </div>
        </div>
        <Card>
          <Checkbox on={includeArchived} onChange={setIncludeArchived} label="Include archived bills" />
          <p className="pl-[34px] text-[12px] leading-snug text-ink-3">Archived bills are part of your financial records, so they are included by default.</p>
        </Card>
        <Note icon={FileText}>CSV and XLSX exports have one row per item. PDF report and ZIP contain printable receipts. This prototype does not create real files.</Note>
      </div>
    </Screen>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-start justify-between gap-3 border-b border-line/60 py-1.5 text-[13px] last:border-0">
      <span className="text-ink-3">{label}</span>
      <span className="max-w-[65%] break-all text-right font-medium">{value}</span>
    </div>
  );
}

/* ---------------- Import ---------------- */

const IMPORT_FILES = [
  { name: "December_bills.xlsx", meta: "XLSX · 124 bills · 1.8 MB", rows: 124, dups: 3 },
  { name: "old_app_export.csv", meta: "CSV · 46 bills · 320 KB", rows: 46, dups: 0 },
  { name: "URbill_backup.json", meta: "JSON · 1,048 bills · 2.4 MB", rows: 1048, dups: 1048 },
];

function HistImport() {
  const { nav } = useApp();
  const [step, setStep] = useState<1 | 2 | 3 | 4 | 5>(1);
  const [file, setFile] = useState(0);
  const [mapOpen, setMapOpen] = useState(false);
  const [progress, setProgress] = useState(0);
  const [skipDups, setSkipDups] = useState(true);
  const [imported, setImported] = useState(0);
  const f = IMPORT_FILES[file];

  const startImport = () => {
    setStep(4);
    setProgress(5);
    const t = window.setInterval(() => {
      setProgress((v) => {
        if (v >= 100) {
          window.clearInterval(t);
          setImported(f.rows - (skipDups ? f.dups : 0));
          setStep(5);
          return 100;
        }
        return v + 16;
      });
    }, 200);
  };

  return (
    <Screen
      header={<TopBar title="Import History" sub={`Step ${step} of 5`} onBack={() => (step > 1 && step < 4 ? setStep((step - 1) as 1 | 2 | 3) : nav.pop())} />}
      footer={
        step === 1 ? <Btn size="lg" full trailing={ArrowRight} onClick={() => setStep(2)}>Choose file</Btn>
          : step === 2 ? <Btn size="lg" full trailing={ArrowRight} onClick={() => setStep(3)}>Preview import</Btn>
            : step === 3 ? <Btn size="lg" full icon={Upload} disabled={!skipDups && f.dups > 0} onClick={() => nav.dialog("importConfirm", { count: f.rows, dups: f.dups, skipDups, go: startImport })}>Import {f.rows - (skipDups ? f.dups : 0)} bills</Btn>
              : step === 4 ? <Btn size="lg" full disabled>Importing…</Btn>
                : <Btn size="lg" full icon={Check} onClick={nav.pop}>Done</Btn>
      }
    >
      <div className="space-y-4 px-4 pt-3">
        <div className="flex gap-1">
          {[1, 2, 3, 4, 5].map((n) => (
            <span key={n} className={cx("h-1.5 flex-1 rounded-full", n <= step ? "bg-primary" : "bg-surface-3")} />
          ))}
        </div>

        {step === 1 && (
          <div className="space-y-3">
            <p className="text-[14px] font-semibold">Import from a file</p>
            <div className="grid grid-cols-3 gap-2">
              {[{ l: "JSON", i: FileText }, { l: "CSV", i: FileSpreadsheet }, { l: "XLSX", i: FileSpreadsheet }].map(({ l, i: I }) => (
                <div key={l} className="rounded-[20px] bg-surface p-3 text-center shadow-e1">
                  <I size={22} className="mx-auto" />
                  <p className="mt-1 text-[12.5px] font-medium">{l}</p>
                </div>
              ))}
            </div>
            <Note icon={FolderOpen}>Files open with the Android document picker. Nothing is uploaded. This prototype uses sample files.</Note>
            <div className="space-y-2">
              {IMPORT_FILES.map((x, i) => (
                <button key={x.name} type="button" onClick={() => setFile(i)} className={cx("press flex w-full items-center gap-3 rounded-[20px] bg-surface p-3 text-left shadow-e1", file === i && "ring-2 ring-primary")}>
                  <span className="grid h-10 w-10 place-items-center rounded-full bg-surface-2"><FileArchive size={18} /></span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[14px] font-medium">{x.name}</span>
                    <span className="block text-[11.5px] text-ink-3">{x.meta}</span>
                  </span>
                  {file === i && <Check size={18} className="text-primary" />}
                </button>
              ))}
            </div>
          </div>
        )}

        {step === 2 && (
          <div className="space-y-3">
            <Card className="space-y-2">
              <p className="text-[15px] font-semibold">Import preview</p>
              <Row label="File" value={f.name} />
              <Row label="Bills found" value={String(f.rows)} />
              <Row label="Date range" value="1 Nov 2025 – 8 Dec 2025" />
              <Row label="Duplicates" value={String(f.dups)} />
              <Row label="Total value" value={inr(f.rows * 412)} />
            </Card>
            <div className="rounded-[20px] bg-surface p-3 shadow-e1">
              <p className="mb-2 text-[12px] font-bold tracking-wide text-ink-3 uppercase">Sample rows</p>
              {[1, 2, 3].map((n) => (
                <div key={n} className="flex items-center justify-between border-b border-line/60 py-1.5 text-[12px] last:border-0">
                  <span>IMP-{100 + n}</span>
                  <span className="text-ink-3">{n + 1} Dec · 3 items</span>
                  <span className="tnum font-medium">{inr(n * 240)}</span>
                </div>
              ))}
            </div>
            <Btn variant="outline" full icon={FileSpreadsheet} onClick={() => setMapOpen((v) => !v)}>{mapOpen ? "Hide column mapping" : "Check column mapping"}</Btn>
            {mapOpen && (
              <div className="anim-fade space-y-2 rounded-[20px] bg-surface p-3 shadow-e1">
                {[["Bill number", "invoice_no"], ["Customer", "party_name"], ["Total", "grand_total"], ["Date", "bill_date"]].map(([a, b]) => (
                  <div key={a} className="flex items-center justify-between gap-2 text-[12.5px]">
                    <span className="text-ink-3">{a}</span>
                    <span className="rounded-full bg-primary-soft px-2.5 py-1 font-mono text-[11px] text-on-primary-soft">{b}</span>
                  </div>
                ))}
                <p className="text-[11px] text-ink-3">Detected automatically. You can change each column before importing.</p>
              </div>
            )}
          </div>
        )}

        {step === 3 && (
          <div className="space-y-3">
            <Note tone="amber" icon={TriangleAlert}>
              <b>{f.dups} bills already exist.</b> Duplicate bill numbers are never imported twice. Your existing bills keep their original data.
            </Note>
            <Card>
              <Checkbox on={skipDups} onChange={setSkipDups} label={`Skip ${f.dups} duplicate bills`} />
              <p className="pl-[34px] text-[12px] leading-snug text-ink-3">Keep this on unless you deliberately want to stop the import.</p>
            </Card>
            <Card>
              <p className="text-[13px] font-semibold">What will change</p>
              <ul className="mt-1 list-disc pl-5 text-[12.5px] leading-relaxed text-ink-2">
                <li>{f.rows - (skipDups ? f.dups : 0)} new bills are added</li>
                <li>Existing bills, items and payments are not merged</li>
                <li>Archived bills stay archived</li>
                <li>Statistics update after the import</li>
              </ul>
            </Card>
          </div>
        )}

        {step === 4 && (
          <div className="flex flex-col items-center py-10">
            <p className="tnum text-[36px] font-semibold">{progress}%</p>
            <div className="mt-3 w-full"><Progress value={progress} /></div>
            <p className="mt-3 text-[13px] text-ink-2">Checking duplicates and saving bills…</p>
          </div>
        )}

        {step === 5 && (
          <div className="flex flex-col items-center py-6 text-center">
            <span className="grid h-20 w-20 place-items-center rounded-full bg-primary-soft text-primary"><CircleCheck size={38} /></span>
            <h2 className="mt-3 text-[19px] font-semibold">Import complete</h2>
            <p className="mt-1 text-[13px] text-ink-2">{imported} bills imported. {skipDups ? f.dups : 0} duplicates skipped.</p>
            <p className="mt-2 max-w-[280px] text-[11.5px] text-ink-3">Prototype simulation. No data was written to a database.</p>
          </div>
        )}
      </div>
    </Screen>
  );
}

function ImportConfirm({ p }: { p: { count: number; dups: number; skipDups: boolean; go: () => void } }) {
  const { nav } = useApp();
  return (
    <Dialog
      icon={Upload}
      tone="primary"
      title={`Import ${p.count - (p.skipDups ? p.dups : 0)} bills?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>Cancel</Btn>
          <Btn onClick={() => (nav.closeDialog(), p.go())}>Import now</Btn>
        </>
      }
    >
      New bills are added to History. Existing bills are not replaced. This can take a few seconds for large files.
    </Dialog>
  );
}

export const screens = { archived: Archived, histExport: HistExport, histImport: HistImport };
export const dialogs = { archivedDelete: ArchivedDelete, importConfirm: ImportConfirm };
export const sheets = {};
