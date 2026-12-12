import { useEffect, useState } from "react";
import {
  Archive,
  Bell,
  Bluetooth,
  BookOpen,
  Check,
  ChevronRight,
  CircleCheck,
  CloudDownload,
  CloudUpload,
  Code,
  CreditCard,
  Download,
  FileDown,
  FileSpreadsheet,
  FileText,
  FileUp,
  HardDrive,
  Image as ImageIcon,
  Info,
  Languages,
  LayoutGrid,
  Lock,
  Monitor,
  Moon,
  Palette,
  PenLine,
  Printer,
  ReceiptText,
  RefreshCw,
  RotateCcw,
  Scale,
  Shield,
  Smartphone,
  Sparkles,
  Store as StoreIcon,
  Sun,
  Trash2,
  TriangleAlert,
  Upload,
  Repeat,
  ScanBarcode,
  Vibrate,
  Volume2,
  Wallet,
  WifiOff,
  X,
  FileWarning,
} from "lucide-react";
import { ACCENTS, type Accent, type AppState, useApp } from "../state";
import { ANNOUNCEMENTS, unreadAnnouncements } from "../announcements";
import { TUTORIALS } from "../Tutorial";
import {
  Btn,
  Card,
  Chip,
  Choice,
  Dialog,
  EmptyState,
  Field,
  GithubMark,
  Group,
  IconBtn,
  Note,
  Progress,
  Radio,
  Row,
  Screen,
  Sheet,
  Spinner,
  StoreLogo,
  Toggle,
  TopBar,
  cx,
  STATUS_H,
} from "../ui";
import { DemoQR } from "./Checkout";
import { DEMO_SIGNATURE } from "./Receipts";

function taxSummary(s: AppState) {
  const parts: string[] = [];
  if (s.taxOn) parts.push(`${s.taxName.trim() || "Tax"} ${s.taxRate}%`);
  if (s.tax2On) parts.push(`${s.tax2Name.trim() || "Second tax"} ${s.tax2Rate}%`);
  return parts.length ? parts.join(" + ") : "No tax";
}

const chev = <ChevronRight size={18} className="text-ink-3" />;

function SettingsLegacy({ p }: { p?: { focus?: string } }) {
  const { s, set, nav } = useApp();
  const scrollTo = (el: HTMLDivElement | null) => {
    if (!el || !p?.focus || el.dataset.scrolled) return;
    const t = el.querySelector<HTMLElement>(`[data-sec="${p.focus}"]`);
    if (t) el.scrollTop = t.offsetTop - 12;
    el.dataset.scrolled = "1";
  };
  const bc = s.barcode;
  const setBc = (patch: Partial<typeof bc>) =>
    set((x) => ({ ...x, barcode: { ...x.barcode, ...patch } }));
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar title="Settings" onBack={nav.pop} />
      </div>
      <div
        ref={scrollTo}
        className="no-scrollbar relative min-h-0 flex-1 space-y-5 overflow-y-auto px-3 pt-2 pb-10"
      >
        <button
          type="button"
          onClick={() => nav.push("set-store")}
          className="press flex w-full items-center gap-3 rounded-[28px] bg-mint p-4 text-left"
        >
          <StoreLogo v={s.store.logo} size={56} />
          <span className="min-w-0 flex-1">
            <span className="block truncate text-[17px] font-bold">{s.store.name}</span>
            <span className="block truncate text-[13px] text-ink-2">{s.store.appName}</span>
            <span className="block truncate text-[12px] text-ink-3">
              {s.store.phone || "Add phone number"}
            </span>
          </span>
          {chev}
        </button>
        <Group title="Billing">
          <Row
            icon={Wallet}
            iconBg="var(--p-peach)"
            title="Payments"
            sub={s.store.upiId || "UPI ID not set"}
            onClick={() => nav.push("set-payments")}
            trailing={chev}
          />
          <Row
            icon={ReceiptText}
            iconBg="var(--p-yellow)"
            title="Bill preferences"
            sub={`Prefix ${s.billPrefix} · ${taxSummary(s)}`}
            onClick={() => nav.push("set-bill")}
            trailing={chev}
          />
          <Row
            icon={Printer}
            iconBg="var(--p-pink)"
            title="Printer"
            sub={s.printer.connected ? s.printer.name : "Not connected"}
            onClick={() => nav.push("set-printer")}
            trailing={
              s.printer.connected ? (
                <Chip tone="green">Connected</Chip>
              ) : (
                <Chip tone="amber">Offline</Chip>
              )
            }
          />
        </Group>
        <div data-sec="barcode">
          <Group
            title="Barcode"
            footer={
              bc.enabled
                ? "A scanner button appears in the centre of the navigation bar. All four navigation destinations stay available."
                : "Turning this off hides the scanner. Barcodes saved on items are kept."
            }
          >
            <Row
              icon={ScanBarcode}
              iconBg="var(--p-mint)"
              title="Barcode Billing"
              sub="Scan product barcodes to add items to bills instantly."
              trailing={
                <Toggle
                  on={bc.enabled}
                  label="Barcode Billing"
                  onChange={(v) => {
                    setBc({ enabled: v });
                    nav.toast(
                      v
                        ? "Barcode Billing on · scanner added"
                        : "Barcode Billing off · scanner hidden",
                    );
                  }}
                />
              }
            />
            {bc.enabled && (
              <div className="anim-fade">
                <Row
                  icon={Repeat}
                  title="Continuous scanning"
                  sub="Keep the camera open after each item"
                  trailing={
                    <Toggle
                      on={bc.continuous}
                      label="Continuous scanning"
                      onChange={(v) => setBc({ continuous: v })}
                    />
                  }
                />
                <Row
                  icon={Volume2}
                  title="Sound after successful scan"
                  trailing={
                    <Toggle
                      on={bc.sound}
                      label="Sound after successful scan"
                      onChange={(v) => setBc({ sound: v })}
                    />
                  }
                />
                <Row
                  icon={Vibrate}
                  title="Vibration after successful scan"
                  trailing={
                    <Toggle
                      on={bc.vibrate}
                      label="Vibration after successful scan"
                      onChange={(v) => setBc({ vibrate: v })}
                    />
                  }
                />
              </div>
            )}
          </Group>
        </div>
        <Group title="Store & look">
          <Row
            icon={StoreIcon}
            iconBg="var(--p-mint)"
            title="Store information"
            sub="Name, logo, address, tax number"
            onClick={() => nav.push("set-store")}
            trailing={chev}
          />
          <Row
            icon={Palette}
            iconBg="var(--p-lavender)"
            title="Appearance & branding"
            sub={`${s.theme[0].toUpperCase() + s.theme.slice(1)} theme · ${ACCENTS[s.accent].name}`}
            onClick={() => nav.push("set-appearance")}
            trailing={chev}
          />
          <Row
            icon={Languages}
            iconBg="var(--p-blue)"
            title="Language"
            sub={{ en: "English", ml: "മലയാളം", hi: "हिन्दी" }[s.language]}
            onClick={() => nav.push("set-language")}
            trailing={chev}
          />
        </Group>
        <Group title="Data">
          <Row
            icon={CloudUpload}
            iconBg="var(--p-blue)"
            title="Backup & restore"
            sub={`Last: ${s.lastBackup}`}
            onClick={() => nav.push("set-backup")}
            trailing={chev}
          />
        </Group>
        <Group title="App">
          <Row
            icon={Info}
            iconBg="var(--p-mint)"
            title="About"
            sub="URbill 1.0.0 · URbill by SNSR"
            onClick={() => nav.push("about")}
            trailing={chev}
          />
        </Group>
      </div>
    </div>
  );
}

function SettingsScreen() {
  const { s, set, nav } = useApp();
  const unread = unreadAnnouncements(s.announcementsRead, s.announcementsCleared).length;
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar
          title="Settings"
          onBack={nav.pop}
          actions={
            <button
              type="button"
              onClick={() => nav.push("announcements")}
              aria-label={unread ? `Announcements, ${unread} unread` : "Announcements"}
              className="relative grid h-11 w-11 place-items-center rounded-full text-ink hover:bg-surface-2"
            >
              <Bell size={21} />
              {unread > 0 && (
                <span className="absolute top-1.5 right-1.5 grid h-4 min-w-4 place-items-center rounded-full bg-danger px-1 text-[9.5px] font-bold text-white ring-2 ring-surface">
                  {unread}
                </span>
              )}
            </button>
          }
        />
      </div>
      <div className="no-scrollbar min-h-0 flex-1 space-y-4 overflow-y-auto px-3 pt-2 pb-10">
        <button
          type="button"
          onClick={() => nav.push("set-store")}
          className="press flex w-full items-center gap-3 rounded-[28px] bg-mint p-4 text-left"
        >
          <StoreLogo v={s.store.logo} size={56} />
          <span className="min-w-0 flex-1">
            <span className="block truncate text-[17px] font-semibold">{s.store.name}</span>
            <span className="block truncate text-[12.5px] text-ink-2">{s.store.appName}</span>
            <span className="block truncate text-[12px] text-ink-3">{s.language === "ml" ? "മലയാളം" : s.language === "hi" ? "हिन्दी" : "English"} · v1.0</span>
          </span>
          {chev}
        </button>

        {s.sampleMode && (
          <button
            type="button"
            onClick={() => nav.push("samples")}
            className="flex w-full items-center gap-2.5 rounded-[18px] bg-warn-soft px-4 py-3 text-left text-[12px] font-medium text-warn"
          >
            <Sparkles size={17} /> Exploring with sample products and demo bills. Start real billing.
            {chev}
          </button>
        )}

        <Group title="Store & Branding">
          <Row icon={StoreIcon} iconBg="var(--p-mint)" title="Store & branding" sub="Name, address, logo, signature, receipt footer" onClick={() => nav.push("set-store")} trailing={chev} />
          <Row icon={ImageIcon} iconBg="var(--p-lavender)" title="Store logo" sub={s.store.logo ? (s.showLogo ? "Shown on receipts" : "Saved · hidden on receipts") : "Not added"} trailing={<Toggle on={s.showLogo} label="Show logo on receipts" onChange={(v) => set((x) => ({ ...x, showLogo: v }))} />} />
          <Row
            icon={PenLine}
            iconBg="var(--p-peach)"
            title="Signature"
            sub={s.signature ? (s.showSignature ? (s.signaturePaidOnly ? "Paid receipts only" : "On every receipt") : "Saved · hidden") : "Draw or upload · optional"}
            onClick={() => nav.push("signature")}
            trailing={chev}
          />
        </Group>

        <Group title="Appearance">
          <Row icon={Palette} iconBg="var(--p-lavender)" title="Theme" sub={s.theme === "amoled" ? "AMOLED black" : s.theme[0].toUpperCase() + s.theme.slice(1)} onClick={() => nav.push("set-appearance")} trailing={chev} />
          <Row icon={LayoutGrid} iconBg="var(--p-blue)" title="Billing layout" sub={s.layout === "list" ? "List · default" : "Grid"} trailing={<Toggle on={s.layout === "grid"} label="Use grid layout" onChange={(v) => set((x) => ({ ...x, layout: v ? "grid" : "list" }))} />} />
        </Group>

        <Group title="Billing">
          <Row icon={ReceiptText} iconBg="var(--p-yellow)" title="Billing preferences" sub={`Prefix ${s.billPrefix} · ${taxSummary(s)} · discount off by default`} onClick={() => nav.push("set-bill")} trailing={chev} />
          <Row icon={Wallet} iconBg="var(--p-peach)" title="Payments" sub={s.store.upiId || "UPI ID not set"} onClick={() => nav.push("set-payments")} trailing={chev} />
          <Row icon={ScanBarcode} iconBg="var(--p-mint)" title="Barcode & Scanner" sub={s.barcode.enabled ? "On · centre scanner shown" : "Off · four equal tabs"} onClick={() => nav.push("set-barcode")} trailing={<Chip tone={s.barcode.enabled ? "green" : "neutral"}>{s.barcode.enabled ? "On" : "Off"}</Chip>} />
        </Group>

        <Group title="Receipt & Printing">
          <Row icon={ReceiptText} iconBg="var(--p-yellow)" title="Receipt templates" sub={`${s.receiptTemplate[0].toUpperCase() + s.receiptTemplate.slice(1)} · ${s.paper === "a4" ? "A4" : s.paper === "a5" ? "A5" : `${s.paper} mm`}`} onClick={() => nav.push("set-receipt")} trailing={chev} />
          <Row icon={Printer} iconBg="var(--p-pink)" title="Printer" sub={s.printer.connected ? s.printer.name : "Not connected"} onClick={() => nav.push("set-printer")} trailing={<Chip tone={s.printer.connected ? "green" : "amber"}>{s.printer.connected ? "Ready" : "Offline"}</Chip>} />
        </Group>

        <Group title="Language">
          <Row icon={Languages} iconBg="var(--p-blue)" title="App language" sub={{ en: "English", ml: "മലയാളം Malayalam", hi: "हिन्दी Hindi" }[s.language]} onClick={() => nav.push("set-language")} trailing={chev} />
        </Group>

        <Group title="Data & Storage">
          <Row icon={Archive} iconBg="var(--p-lavender)" title="Archived Bills" sub={`${s.bills.filter((b) => b.archived).length} archived · included in statistics`} onClick={() => nav.push("archived")} trailing={chev} />
          <Row icon={FileSpreadsheet} iconBg="var(--p-yellow)" title="Import & export" sub="Bills, products and reports" onClick={() => nav.push("set-data")} trailing={chev} />
          <Row icon={HardDrive} iconBg="var(--p-mint)" title="Storage" sub="Sample data and local space" onClick={() => nav.push("set-data")} trailing={chev} />
        </Group>

        <Group title="Backup & Restore">
          <Row icon={CloudUpload} iconBg="var(--p-blue)" title="Backup & restore" sub={`Last: ${s.lastBackup}`} onClick={() => nav.push("set-backup")} trailing={chev} />
        </Group>

        <Group title="Help">
          <Row icon={BookOpen} iconBg="var(--p-coral)" title="Tutorials" sub={`${s.tutorialsSeen.length}/${8} completed · replay anytime`} onClick={() => nav.push("set-tutorials")} trailing={chev} />
          <Row icon={Bell} iconBg="var(--p-pink)" title="Developer announcements" sub={unread ? `${unread} unread` : "All read"} onClick={() => nav.push("announcements")} trailing={unread ? <Chip tone="red">{unread}</Chip> : chev} />
        </Group>

        <Group title="App">
          <Row icon={Info} iconBg="var(--p-mint)" title="About URbill" sub="URbill by SNSR · Developer SNSR · v1.0" onClick={() => nav.push("about")} trailing={chev} />
          <Row icon={RefreshCw} iconBg="var(--p-blue)" title="Check for Update" sub="Optional · GitHub releases" onClick={() => nav.push("update")} trailing={chev} />
        </Group>
        <p className="px-3 pb-4 text-center text-[11px] text-ink-3">URbill by SNSR · Offline-first billing</p>
      </div>
    </div>
  );
}

function StoreInfo() {
  const { s, set, nav } = useApp();
  const [f, setF] = useState(s.store);
  return (
    <Screen
      header={<TopBar title="Store information" onBack={nav.pop} />}
      footer={
        <Btn
          size="lg"
          full
          disabled={!f.name.trim()}
          onClick={() => (
            set((x) => ({ ...x, store: { ...x.store, ...f, logo: x.store.logo } })),
            nav.pop(),
            nav.toast("Store details saved")
          )}
        >
          Save
        </Btn>
      }
    >
      <div className="space-y-4 px-4 pt-4">
        <div className="flex items-center gap-4">
          <StoreLogo v={s.store.logo} size={72} />
          <div className="flex gap-2">
            <Btn variant="tonal" size="sm" onClick={() => nav.sheet("logoPick")}>
              Change logo
            </Btn>
          </div>
        </div>
        <Field
          label="Store name *"
          value={f.name}
          onChange={(v) => setF({ ...f, name: v })}
          error={!f.name.trim() && "Store name is required"}
        />
        <Field
          label="Address"
          optional
          multiline
          value={f.address}
          onChange={(v) => setF({ ...f, address: v })}
        />
        <Field
          label="Phone number"
          optional
          value={f.phone}
          onChange={(v) => setF({ ...f, phone: v })}
          inputMode="tel"
        />
        <Field
          label="Tax number"
          optional
          value={f.gstin}
          onChange={(v) => setF({ ...f, gstin: v.toUpperCase().slice(0, 30) })}
          hint="GSTIN, VATIN or TIN. It is hidden on receipts until you enable it."
        />
        <div className="flex items-center gap-3 rounded-[22px] bg-surface p-4 shadow-e1">
          <span className="grid h-10 w-10 place-items-center rounded-full bg-primary-soft text-on-primary-soft"><Shield size={19} /></span>
          <div className="min-w-0 flex-1">
            <p className="text-[14px] font-medium">Show tax number on receipts</p>
            <p className="text-[11.5px] text-ink-3">Off by default · turn on only if your shop needs it</p>
          </div>
          <Toggle on={s.showTaxId} label="Show tax number on receipts" onChange={(v) => set((x) => ({ ...x, showTaxId: v }))} />
        </div>
        {s.showTaxId && (
          <Field
            label="Tax number label"
            value={s.taxIdLabel}
            onChange={(v) => set((x) => ({ ...x, taxIdLabel: v.toUpperCase().slice(0, 12) }))}
            placeholder="GSTIN"
            hint="Use GSTIN, VATIN, TIN or your local name."
          />
        )}
        <Group title="Branding">
          <Row
            icon={ImageIcon}
            title="Store logo"
            sub={s.store.logo ? "Logo saved" : "No logo · default icon used"}
            onClick={() => nav.sheet("logoPick")}
            trailing={<Toggle on={s.showLogo} label="Show logo" onChange={(v) => set((x) => ({ ...x, showLogo: v }))} />}
          />
          <Row
            icon={PenLine}
            title="Signature"
            sub={s.signature ? "Saved · drawn or uploaded" : "Optional · draw or upload"}
            onClick={() => nav.push("signature")}
            trailing={<Toggle on={s.showSignature} label="Show signature" onChange={(v) => set((x) => ({ ...x, showSignature: v && !!x.signature }))} />}
          />
        </Group>
        <Field
          label="Receipt footer"
          optional
          multiline
          value={s.thanks}
          onChange={(v) => set((x) => ({ ...x, thanks: v }))}
          hint="Shown at the bottom of the white receipt. Leave empty to hide it."
        />
        <div className="rounded-[24px] bg-surface p-3 shadow-e1">
          <p className="mb-2 px-1 text-[11px] font-semibold tracking-[0.08em] text-ink-3 uppercase">Branding preview</p>
          <div className="rounded-[16px] bg-surface-2 p-2">
            <div className="flex h-11 items-center gap-2 rounded-full bg-surface px-1.5 shadow-e1">
              <StoreLogo v={s.store.logo} size={32} />
              <span className="truncate text-[13px] font-medium">{f.name || "Store name"}</span>
            </div>
            <div className="mt-2 rounded-[12px] bg-white p-3 text-[#202420]">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  {s.showLogo && <StoreLogo v={s.store.logo} size={22} />}
                  <span className="text-[11px] font-semibold">{f.name || "Store name"}</span>
                </div>
                <span className="text-[8px] tracking-wide text-[#7a8177]">BILL</span>
              </div>
              <div className="mt-2 flex items-center justify-between border-t border-dashed border-[#dce1d7] pt-1.5 text-[8.5px] text-[#5a6158]">
                <span>Sample item · 1 pc</span>
                <span>₹100</span>
              </div>
              <div className="mt-1 flex items-center justify-between text-[9px] font-semibold">
                <span>Total</span>
                <span>₹100</span>
              </div>
              {s.showSignature && s.signature && <img src={s.signature.kind === "image" ? s.signature.src : DEMO_SIGNATURE} alt="Signature preview" className="ml-auto mt-1 h-6 object-contain" />}
              {s.showReceiptFooter && s.thanks && <p className="mt-1 text-center text-[7.5px] text-[#7a8177]">{s.thanks}</p>}
            </div>
          </div>
        </div>
        <Note icon={Info}>
          Changes apply to new bills. Old bills keep the store details they were created with.
        </Note>
      </div>
    </Screen>
  );
}

function Appearance() {
  const { s, set, nav } = useApp();
  const setT = (theme: AppState["theme"]) => set((x) => ({ ...x, theme }));
  return (
    <Screen header={<TopBar title="Appearance & branding" onBack={nav.pop} />}>
      <div className="space-y-5 px-3 pt-3">
        <Card className="space-y-4">
          <div className="flex items-center gap-3">
            <div className="flex-1">
              <p className="text-[15px] font-bold">Custom app name</p>
              <p className="text-[12px] text-ink-3">Shown in the app, on bills and shortcut</p>
            </div>
            <Toggle
              on={s.store.customAppName}
              onChange={(v) =>
                set((x) => ({
                  ...x,
                  store: {
                    ...x.store,
                    customAppName: v,
                    appName: v ? x.store.appName : `${x.store.name} Bill`,
                  },
                }))
              }
            />
          </div>
          {s.store.customAppName && (
            <Field
              value={s.store.appName}
              onChange={(v) => set((x) => ({ ...x, store: { ...x.store, appName: v } }))}
              placeholder={`${s.store.name} Bill`}
            />
          )}
          <div className="flex items-center gap-3 border-t border-line/70 pt-3">
            <StoreLogo v={s.store.logo} size={48} />
            <div className="flex-1">
              <p className="text-[14px] font-semibold">Custom logo</p>
              <p className="text-[12px] text-ink-3">
                {s.store.logo ? "Using your logo" : "Using default icon"}
              </p>
            </div>
            <Btn variant="tonal" size="sm" onClick={() => nav.sheet("logoPick")}>
              Change
            </Btn>
          </div>
        </Card>

        <section>
          <h3 className="mb-2 px-4 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">
            Theme
          </h3>
          <p className="mb-2 px-2 text-[12px] text-ink-3">Dark is the default. AMOLED uses pure black to save power on OLED screens.</p>
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                ["light", "Light", Sun],
                ["dark", "Dark", Moon],
                ["system", "System", Monitor],
                ["amoled", "AMOLED black", Moon],
              ] as const
            ).map(([k, l, I]) => (
              <button
                key={k}
                type="button"
                onClick={() => setT(k)}
                className={cx(
                  "press rounded-[22px] bg-surface p-2 shadow-e1",
                  s.theme === k && "ring-[2.5px] ring-primary",
                )}
              >
                <div
                  className={cx(
                    "h-16 overflow-hidden rounded-[16px] p-1.5",
                    k === "amoled"
                      ? "bg-black"
                      : k === "dark"
                        ? "bg-[#101310]"
                        : k === "light"
                          ? "bg-[#F7F8F5]"
                          : "bg-[linear-gradient(90deg,#F7F8F5_50%,#101310_50%)]",
                  )}
                >
                  <div
                    className={cx("h-3 rounded-full", k === "dark" || k === "amoled" ? "bg-[#232823]" : "bg-white")}
                  />
                  <div className="mt-1.5 grid grid-cols-2 gap-1">
                    <div className="h-3 rounded-full bg-[#FFE4BF]" />
                    <div className="h-3 rounded-full bg-[#D6E8FF]" />
                    <div className="h-3 rounded-full bg-[#E6DFFF]" />
                    <div className="h-3 rounded-full bg-[#E0EDC9]" />
                  </div>
                </div>
                <span className="mt-1.5 flex items-center justify-center gap-1 text-[13px] font-semibold">
                  <I size={14} /> {l}
                </span>
              </button>
            ))}
          </div>
        </section>

        <section>
          <h3 className="mb-2 px-4 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">
            Accent colour
          </h3>
          <div className="flex justify-between rounded-[24px] bg-surface p-3 shadow-e1">
            {(Object.keys(ACCENTS) as Accent[]).map((a) => (
              <button
                key={a}
                type="button"
                aria-label={ACCENTS[a].name}
                onClick={() => set((x) => ({ ...x, accent: a }))}
                className={cx(
                  "press grid h-12 w-12 place-items-center rounded-full",
                  s.accent === a && "ring-[2.5px] ring-ink ring-offset-2 ring-offset-surface",
                )}
                style={{ background: ACCENTS[a].light }}
              >
                {s.accent === a && <Check size={20} className="text-white" strokeWidth={3} />}
              </button>
            ))}
          </div>
        </section>

        <Group
          title="Home screen"
          footer="Android adds a pinned shortcut with your name and logo. The installed app's original icon and name in the app drawer don't change."
        >
          <Row
            icon={Smartphone}
            iconBg="var(--p-blue)"
            title="Personalized shortcut"
            sub={`“${s.store.appName}”`}
            trailing={
              <Btn
                size="sm"
                variant="tonal"
                onClick={() => nav.toast("Shortcut request sent to Android")}
              >
                Add
              </Btn>
            }
          />
        </Group>
        <Group>
          <Row
            icon={RotateCcw}
            danger
            title="Reset branding"
            sub="Default name, icon and green accent"
            onClick={() => (
              set((x) => ({
                ...x,
                accent: "green",
                store: {
                  ...x.store,
                  logo: null,
                  customAppName: false,
                  appName: `${x.store.name} Bill`,
                },
              })),
              nav.toast("Branding reset")
            )}
          />
        </Group>
      </div>
    </Screen>
  );
}

const UPI_RE = /^[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}$/;
function Payments({ p }: { p?: { upi?: string } }) {
  const { s, set, nav } = useApp();
  const [upi, setUpi] = useState(p?.upi ?? s.store.upiId);
  const [name, setName] = useState(s.store.upiName);
  const bad = !!upi && !UPI_RE.test(upi);
  return (
    <Screen
      header={<TopBar title="Payments" onBack={nav.pop} />}
      footer={
        <Btn
          size="lg"
          full
          disabled={bad}
          onClick={() => (
            set((x) => ({ ...x, store: { ...x.store, upiId: upi, upiName: name } })),
            nav.pop(),
            nav.toast("Payment settings saved")
          )}
        >
          Save
        </Btn>
      }
    >
      <div className="space-y-4 px-4 pt-4">
        <Field
          label="UPI ID"
          optional
          value={upi}
          onChange={setUpi}
          placeholder="yourshop@okaxis"
          error={bad && "Invalid UPI ID. It should look like name@bank"}
          hint="Used only to show a QR with the exact amount. Payments are never verified automatically."
        />
        <Field
          label="Account holder name"
          optional
          value={name}
          onChange={setName}
          placeholder="As shown in UPI apps"
        />
        {!bad && upi && (
          <div className="flex items-center gap-4 rounded-[24px] bg-white p-4 text-[#202420] shadow-e1">
            <DemoQR size={88} />
            <div>
              <p className="text-[11px] font-bold text-[#8C1D18]">DEMO PREVIEW</p>
              <p className="text-[14px] font-bold">{name || s.store.name}</p>
              <p className="text-[12px] text-[#555d54]">{upi}</p>
            </div>
          </div>
        )}
        <Group
          title="Available payment methods"
          footer="Credit saves the bill as unpaid. Custom payments are recorded as paid with your own method name."
        >
          {(["cash", "upi", "credit", "custom"] as const).map((m) => (
            <Row
              key={m}
              title={{ cash: "Cash", upi: "UPI", credit: "Credit (pay later)", custom: "Custom (card / other)" }[m]}
              trailing={
                <Toggle
                  on={s.methods[m]}
                  onChange={(v) =>
                    set((x) => ({
                      ...x,
                      methods: {
                        ...x.methods,
                        [m]: v || Object.values({ ...x.methods, [m]: v }).every((z) => !z),
                      },
                    }))
                  }
                />
              }
            />
          ))}
        </Group>
        <Group title="Saved custom payments" footer="These names appear in checkout. Add a new one from the Custom payment card.">
          {s.customPayMethods.length === 0 ? (
            <Row icon={CreditCard} title="No custom payments yet" sub="Add one at checkout under Custom" />
          ) : (
            s.customPayMethods.map((m) => (
              <Row
                key={m}
                icon={CreditCard}
                title={m}
                trailing={
                  <IconBtn
                    icon={Trash2}
                    label={`Remove ${m}`}
                    size={32}
                    className="text-danger"
                    onClick={() => set((x) => ({ ...x, customPayMethods: x.customPayMethods.filter((v) => v !== m) }))}
                  />
                }
              />
            ))
          )}
        </Group>
      </div>
    </Screen>
  );
}

function BillPrefs() {
  const { s, set, nav } = useApp();
  return (
    <Screen header={<TopBar title="Bill preferences" onBack={nav.pop} />}>
      <div className="space-y-5 px-3 pt-3">
        <Group title="Default receipt format">
          <div className="px-4">
            {(
              [
                ["digital", "Digital receipt", "For WhatsApp and sharing"],
                ["pdf", "PDF (A4)", "For records and GST"],
                ["58", "Thermal 58 mm", "Small Bluetooth printers"],
                ["80", "Thermal 80 mm", "Wide counter printers"],
              ] as const
            ).map(([k, l, sub]) => (
              <Radio
                key={k}
                on={s.receiptFormat === k}
                onChange={() => set((x) => ({ ...x, receiptFormat: k }))}
                label={l}
                sub={sub}
              />
            ))}
          </div>
        </Group>
        <Card className="space-y-3">
          <Field
            label="Bill number prefix"
            value={s.billPrefix}
            onChange={(v) => set((x) => ({ ...x, billPrefix: v.toUpperCase().slice(0, 6) }))}
            hint={
              <>
                Next bill: <b className="text-ink">{s.billPrefix}1049</b>
              </>
            }
          />
          <Field
            label="Thank-you message"
            value={s.thanks}
            onChange={(v) => set((x) => ({ ...x, thanks: v }))}
            multiline
          />
        </Card>
        <Card className="space-y-4">
          <div className="flex items-center gap-3">
            <div className="flex-1">
              <p className="text-[15px] font-semibold">Taxes</p>
              <p className="text-[12px] text-ink-3">Optional · added after discount</p>
            </div>
            <Toggle on={s.taxOn} label="First tax" onChange={(v) => set((x) => ({ ...x, taxOn: v }))} />
          </div>
          {s.taxOn && (
            <div className="anim-fade space-y-3">
              <Field
                label="Tax name"
                value={s.taxName}
                onChange={(v) => set((x) => ({ ...x, taxName: v.slice(0, 20) }))}
                placeholder="GST"
                hint="Use the name in your country: GST, VAT, Sales Tax and so on."
              />
              <Field
                label="Rate %"
                value={String(s.taxRate)}
                onChange={(v) => {
                  const n = Math.min(100, Math.max(0, Number(v.replace(/[^0-9.]/g, "")) || 0));
                  set((x) => ({ ...x, taxRate: n }));
                }}
                inputMode="decimal"
                hint="Choose a common rate or type your own."
              />
              <div className="flex flex-wrap gap-2">
                {[0, 5, 12, 18, 28].map((r) => (
                  <Choice key={r} active={s.taxRate === r} onClick={() => set((x) => ({ ...x, taxRate: r }))}>
                    {r}%
                  </Choice>
                ))}
              </div>
            </div>
          )}
          <div className="flex items-center gap-3 border-t border-line/70 pt-4">
            <div className="min-w-0 flex-1">
              <p className="text-[14px] font-medium">Second tax</p>
              <p className="text-[11.5px] text-ink-3">Optional extra tax · shown separately</p>
            </div>
            <Toggle on={s.tax2On} label="Second tax" onChange={(v) => set((x) => ({ ...x, tax2On: v }))} />
          </div>
          {s.tax2On && (
            <div className="anim-fade space-y-3">
              <Field
                label="Second tax name"
                value={s.tax2Name}
                onChange={(v) => set((x) => ({ ...x, tax2Name: v.slice(0, 20) }))}
                placeholder="Sales Tax"
              />
              <Field
                label="Second rate %"
                value={String(s.tax2Rate)}
                onChange={(v) => {
                  const n = Math.min(100, Math.max(0, Number(v.replace(/[^0-9.]/g, "")) || 0));
                  set((x) => ({ ...x, tax2Rate: n }));
                }}
                inputMode="decimal"
              />
              <div className="flex flex-wrap gap-2">
                {[1, 2, 3, 5, 12].map((r) => (
                  <Choice key={r} active={s.tax2Rate === r} onClick={() => set((x) => ({ ...x, tax2Rate: r }))}>
                    {r}%
                  </Choice>
                ))}
              </div>
            </div>
          )}
          <div className="flex items-center gap-3 border-t border-line/70 pt-4">
            <div className="min-w-0 flex-1">
              <p className="text-[14px] font-medium">Tax number on receipts</p>
              <p className="truncate text-[11.5px] text-ink-3">
                {s.store.gstin ? `${s.taxIdLabel || "Tax No."} · ${s.store.gstin}` : "Add a number in Store & Branding"}
              </p>
            </div>
            <Toggle on={s.showTaxId} label="Show tax number on receipts" onChange={(v) => set((x) => ({ ...x, showTaxId: v }))} />
          </div>
          <div className="flex items-center gap-3 border-t border-line/70 pt-4">
            <p className="flex-1 text-[14px] font-medium">Show logo on receipts</p>
            <Toggle on={s.showLogo} label="Show logo on receipts" onChange={(v) => set((x) => ({ ...x, showLogo: v }))} />
          </div>
          <Note icon={Info}>Each tax appears as its own line on checkout and receipts. The tax number stays hidden until enabled.</Note>
        </Card>
      </div>
    </Screen>
  );
}

function PrinterScreen() {
  const { s, set, nav } = useApp();
  const [scan, setScan] = useState(false);
  const devices = ["RPP02N · 58 mm", "Everycom EC-80", "MTP-II"];
  return (
    <Screen header={<TopBar title="Printer" onBack={nav.pop} />}>
      <div className="space-y-4 px-3 pt-3">
        <div
          className={cx(
            "flex items-center gap-3 rounded-[26px] p-4",
            s.printer.connected ? "bg-primary-soft text-on-primary-soft" : "bg-warn-soft text-warn",
          )}
        >
          <span className="grid h-12 w-12 place-items-center rounded-full bg-surface text-ink">
            <Printer size={22} />
          </span>
          <div className="flex-1">
            <p className="text-[15px] font-bold">
              {s.printer.connected ? "Connected" : "Printer disconnected"}
            </p>
            <p className="text-[12.5px] opacity-80">
              {s.printer.connected
                ? `${s.printer.name} · Bluetooth`
                : "Turn the printer on and keep it close"}
            </p>
          </div>
          {s.printer.connected && (
            <Btn
              size="sm"
              variant="surface"
              onClick={() => set((x) => ({ ...x, printer: { ...x.printer, connected: false } }))}
            >
              Disconnect
            </Btn>
          )}
        </div>
        <Group title="Bluetooth printers">
          {devices.map((d) => {
            const on = s.printer.connected && s.printer.name === d;
            return (
              <Row
                key={d}
                icon={Bluetooth}
                iconBg="var(--p-blue)"
                title={d}
                sub={on ? "Connected" : "Paired"}
                trailing={
                  on ? (
                    <CircleCheck size={22} className="text-primary" />
                  ) : (
                    <Btn
                      size="sm"
                      variant="tonal"
                      onClick={() =>
                        set((x) => ({ ...x, printer: { ...x.printer, connected: true, name: d } }))
                      }
                    >
                      Connect
                    </Btn>
                  )
                }
              />
            );
          })}
          <div className="border-t border-line/70 p-3">
            <Btn
              variant="text"
              full
              icon={scan ? undefined : RefreshCw}
              onClick={() => (setScan(true), window.setTimeout(() => setScan(false), 1600))}
            >
              {scan ? (
                <>
                  <Spinner size={16} /> Scanning…
                </>
              ) : (
                "Scan for printers"
              )}
            </Btn>
          </div>
        </Group>
        <Group title="Paper size">
          <div className="flex gap-2 p-3">
            {(["58", "80"] as const).map((w) => (
              <Choice
                key={w}
                active={s.printer.paper === w}
                className="flex-1"
                onClick={() => set((x) => ({ ...x, printer: { ...x.printer, paper: w } }))}
              >
                {w} mm
              </Choice>
            ))}
          </div>
        </Group>
        <Btn
          variant="outline"
          size="lg"
          full
          icon={Printer}
          onClick={() =>
            s.printer.connected ? nav.toast("Test page sent to printer") : nav.dialog("printerOff")
          }
        >
          Test print
        </Btn>
      </div>
    </Screen>
  );
}

function Backup() {
  const { s, set, nav, interactive } = useApp();
  const [auto, setAuto] = useState(true);
  const [pw, setPw] = useState(false);
  useEffect(() => {
    if (!interactive || s.backup !== "progress") return;
    const t = window.setInterval(() => {
      set((x) => {
        if (x.backup !== "progress") return x;
        const n = x.backupProgress + 18;
        return n >= 100
          ? { ...x, backup: "done", backupProgress: 100, lastBackup: "Just now · Local storage" }
          : { ...x, backupProgress: n };
      });
    }, 350);
    return () => window.clearInterval(t);
  }, [s.backup, interactive]);
  const start = () => set((x) => ({ ...x, backup: "progress", backupProgress: 6 }));
  return (
    <Screen
      header={
        <TopBar title="Backup & restore" sub="Works without a Google account" onBack={nav.pop} />
      }
    >
      <div className="space-y-4 px-3 pt-3">
        {s.backup === "progress" ? (
          <Card className="anim-fade space-y-3">
            <div className="flex items-center gap-3">
              <Spinner />
              <div className="flex-1">
                <p className="text-[15px] font-bold">Creating backup…</p>
                <p className="text-[12px] text-ink-3">186 items · 1,048 bills · images</p>
              </div>
              <span className="tnum text-[14px] font-bold">{s.backupProgress}%</span>
            </div>
            <Progress value={s.backupProgress} />
            <p className="text-[12px] text-ink-3">Keep the app open. Billing still works.</p>
          </Card>
        ) : s.backup === "failed" ? (
          <Note tone="red" icon={TriangleAlert}>
            <b>Backup failed.</b> Not enough storage in the selected folder. Free up space or choose
            another location.
            <div className="mt-2">
              <Btn size="sm" variant="danger" icon={RefreshCw} onClick={start}>
                Try again
              </Btn>
            </div>
          </Note>
        ) : s.backup === "invalid" ? (
          <Note tone="red" icon={FileWarning}>
            <b>Can't read this backup.</b> “sales_export.csv” is not a full backup file. Choose a
            .urbill file, or use CSV import for products.
          </Note>
        ) : (
          <div
            className={cx(
              "flex items-center gap-3 rounded-[26px] p-4",
              s.backup === "done"
                ? "anim-pop bg-primary-soft text-on-primary-soft"
                : "bg-surface shadow-e1",
            )}
          >
            <span className="grid h-12 w-12 place-items-center rounded-full bg-mint text-ink">
              <CircleCheck size={22} />
            </span>
            <div className="flex-1">
              <p className="text-[15px] font-bold">
                {s.backup === "done" ? "Backup complete" : "Last successful backup"}
              </p>
              <p className="text-[12.5px] opacity-80">{s.lastBackup}</p>
            </div>
          </div>
        )}

        <Group title="This phone · Local">
          <Row
            icon={HardDrive}
            iconBg="var(--p-mint)"
            title="Export complete backup"
            sub="Save a .urbill file to any folder"
            onClick={start}
            trailing={chev}
          />
          <Row
            icon={Upload}
            iconBg="var(--p-mint)"
            title="Import complete backup"
            sub="Replaces data after you confirm"
            onClick={() => nav.dialog("restoreConfirm", { file: "MyStore_2025-12-08.urbill" })}
            trailing={chev}
          />
        </Group>
        <Group
          title="Google Drive · Cloud"
          footer="Uses Android's file picker with your own Google account. This app never asks you to sign in."
        >
          <Row
            icon={CloudUpload}
            iconBg="var(--p-blue)"
            title="Save backup to Google Drive"
            onClick={start}
            trailing={chev}
          />
          <Row
            icon={CloudDownload}
            iconBg="var(--p-blue)"
            title="Restore from Google Drive"
            onClick={() =>
              nav.dialog("restoreConfirm", { file: "Drive · MyStore_2025-11-30.urbill" })
            }
            trailing={chev}
          />
        </Group>
        <Group title="Options">
          <Row
            icon={RefreshCw}
            title="Automatic daily backup"
            sub="To the folder you choose, where supported"
            trailing={<Toggle on={auto} onChange={setAuto} />}
          />
          <Row
            icon={Lock}
            title="Password-protect backups"
            sub="You'll need it to restore"
            trailing={<Toggle on={pw} onChange={setPw} />}
          />
          {pw && (
            <div className="anim-fade px-4 pb-4">
              <Field
                value="••••••••"
                icon={Lock}
                hint="There's no way to recover a forgotten password."
              />
            </div>
          )}
        </Group>
        <Group title="Import & export data">
          <Row
            icon={FileSpreadsheet}
            iconBg="var(--p-yellow)"
            title="Products CSV"
            sub="Import or export your item list"
            trailing={
              <div className="flex gap-1">
                <Btn size="sm" variant="tonal">
                  Import
                </Btn>
                <Btn size="sm" variant="tonal">
                  Export
                </Btn>
              </div>
            }
          />
          <Row
            icon={FileText}
            iconBg="var(--p-yellow)"
            title="Sales report"
            sub="CSV or PDF for any date range"
            onClick={() => nav.toast("Report saved to Downloads")}
            trailing={<Download size={18} className="text-ink-3" />}
          />
          <Row
            icon={Download}
            iconBg="var(--p-yellow)"
            title="Export all data"
            sub="Readable JSON archive"
            onClick={start}
            trailing={chev}
          />
        </Group>
      </div>
    </Screen>
  );
}

function Language() {
  const { s, set, nav } = useApp();
  const opts = [
    ["en", "English", "Chicken · ₹160/kg · Add to Bill"],
    ["ml", "മലയാളം Malayalam", "കോഴി · ₹160/kg · ബില്ലിൽ ചേർക്കുക"],
    ["hi", "हिन्दी Hindi", "चिकन · ₹160/kg · बिल में जोड़ें"],
  ] as const;
  return (
    <Screen header={<TopBar title="Language" onBack={nav.pop} />}>
      <div className="space-y-3 px-3 pt-3">
        {opts.map(([k, l, ex]) => (
          <button
            key={k}
            type="button"
            onClick={() => set((x) => ({ ...x, language: k }))}
            className={cx(
              "press w-full rounded-[24px] bg-surface p-4 text-left shadow-e1",
              s.language === k && "ring-[2.5px] ring-primary",
            )}
          >
            <span className="flex items-center justify-between">
              <span className="text-[16px] font-bold">{l}</span>
              {s.language === k && <CircleCheck size={22} className="text-primary" />}
            </span>
            <span className="mt-1 block text-[14px] text-ink-2">{ex}</span>
          </button>
        ))}
        <p className="px-2 text-[12px] text-ink-3">
          Product names stay exactly as you typed them in any language.
        </p>
      </div>
    </Screen>
  );
}

function About() {
  const { s, nav } = useApp();
  return (
    <Screen header={<TopBar title="About" onBack={nav.pop} />}>
      <div className="space-y-4 px-3 pt-4">
        <div className="flex flex-col items-center rounded-[28px] bg-surface p-6 text-center shadow-e1">
          <StoreLogo v={s.store.logo} size={72} />
          <p className="mt-3 text-[20px] font-bold">{s.store.appName}</p>
          <p className="text-[13px] text-ink-3">{s.store.name}</p>
          <p className="mt-2 rounded-full bg-surface-2 px-3 py-1 text-[12px] font-semibold text-ink-2">
            Installed Version: 1.0 · Offline-first
          </p>
          <Btn className="mt-4" icon={RefreshCw} onClick={() => nav.push("update")}>
            Check for Update
          </Btn>
          <p className="mt-2 text-[11.5px] text-ink-3">
            Only checks when you tap. No background checks.
          </p>
        </div>
        <div className="rounded-[26px] bg-mint p-4">
          <div className="flex items-center gap-3">
            <StoreLogo v={null} size={44} />
            <div>
              <p className="text-[18px] leading-tight font-bold tracking-[-0.01em]">URbill</p>
              <p className="text-[12.5px] font-semibold text-ink-2">URbill by SNSR</p>
            </div>
          </div>
          <p className="mt-3 text-[11px] font-bold tracking-[0.08em] text-ink-2 uppercase">
            Developer · SNSR
          </p>
          <p className="mt-0.5 text-[16px] font-bold">Sabarinadh S R</p>
          <div className="mt-3 space-y-2">
            <a
              href="https://github.com/itzSNSR"
              target="_blank"
              rel="noreferrer"
              className="flex min-h-11 w-full items-center gap-2 rounded-full bg-surface px-4 py-2 text-[13px] font-semibold shadow-e1"
            >
              <GithubMark size={17} />
              <span className="min-w-0 flex-1 truncate">Developer GitHub · github.com/itzSNSR</span>
              <ChevronRight size={16} className="text-ink-3" />
            </a>
            <a
              href="https://github.com/itzSNSR/URbill"
              target="_blank"
              rel="noreferrer"
              className="flex min-h-11 w-full items-center gap-2 rounded-full bg-surface px-4 py-2 text-[13px] font-semibold shadow-e1"
            >
              <GithubMark size={17} />
              <span className="min-w-0 flex-1 truncate">Project GitHub · github.com/itzSNSR/URbill</span>
              <ChevronRight size={16} className="text-ink-3" />
            </a>
          </div>
          <p className="mt-3 text-[11.5px] leading-snug text-ink-2">URbill by SNSR · Developer: SNSR · Installed Version: 1.0</p>
        </div>
        <Group>
          <Row
            icon={Shield}
            title="Privacy policy"
            sub="Your data stays on your phone"
            trailing={chev}
            onClick={() => {}}
          />
          <Row icon={Code} title="Open-source licenses" trailing={chev} onClick={() => {}} />
          <Row icon={Scale} title="Terms of use" trailing={chev} onClick={() => {}} />
        </Group>
      </div>
    </Screen>
  );
}

function Update() {
  const { s, set, nav, interactive } = useApp();
  const u = s.update;
  useEffect(() => {
    if (!interactive) return;
    if (u === "checking") {
      const t = window.setTimeout(
        () => set((x) => ({ ...x, update: x.online ? "available" : "offline" })),
        1300,
      );
      return () => window.clearTimeout(t);
    }
    if (u === "downloading") {
      const t = window.setInterval(
        () =>
          set((x) =>
            x.update !== "downloading"
              ? x
              : x.updateProgress >= 100
                ? { ...x, update: "ready" }
                : { ...x, updateProgress: Math.min(100, x.updateProgress + 12) },
          ),
        300,
      );
      return () => window.clearInterval(t);
    }
  }, [u, interactive]);
  const check = () => set((x) => ({ ...x, update: "checking", updateProgress: 0 }));
  return (
    <Screen
      header={
        <TopBar
          title="Software update"
          onBack={() => (
            set((x) => ({ ...x, update: x.update === "downloading" ? x.update : "idle" })),
            nav.pop()
          )}
        />
      }
    >
      <div className="space-y-4 px-4 pt-4">
        <div className="flex items-center gap-3 rounded-[24px] bg-surface p-4 shadow-e1">
          <StoreLogo v={s.store.logo} size={48} />
          <div className="flex-1">
            <p className="text-[15px] font-semibold">{s.store.appName}</p>
            <p className="text-[12.5px] text-ink-3">Installed version 1.0</p>
          </div>
          <Chip tone="neutral">Offline check</Chip>
        </div>
        <div className="rounded-[18px] bg-surface-2 p-2">
          <p className="px-1 pb-1.5 text-[10.5px] font-semibold tracking-[0.06em] text-ink-3 uppercase">Prototype states</p>
          <div className="no-scrollbar flex gap-1.5 overflow-x-auto">
            {(["idle", "checking", "latest", "available", "downloading", "ready", "offline", "failed", "invalid"] as const).map((k) => (
              <button key={k} type="button" onClick={() => set((x) => ({ ...x, update: k, updateProgress: k === "downloading" ? 30 : 0 }))} className={cx("h-7 shrink-0 rounded-full px-2.5 text-[10.5px] font-semibold capitalize", s.update === k ? "bg-ink text-bg" : "bg-surface text-ink-2")}>{k}</button>
            ))}
          </div>
        </div>

        {u === "idle" && (
          <div className="py-6 text-center">
            <p className="mx-auto max-w-[280px] text-[14px] text-ink-2">
              This app never checks for updates on its own. Tap below whenever you want to look.
            </p>
            <Btn className="mt-5" size="lg" icon={RefreshCw} onClick={check}>
              Check for Update
            </Btn>
          </div>
        )}
        {u === "checking" && (
          <div className="flex flex-col items-center py-10">
            <Spinner size={40} />
            <p className="mt-4 text-[15px] font-semibold">Checking for update…</p>
            <p className="text-[12px] text-ink-3">Contacting github.com/itzSNSR</p>
          </div>
        )}
        {u === "latest" && (
          <EmptyState
            icon={CircleCheck}
            tone={0}
            title="You're on the latest version"
            body="1.0.0 is the newest release."
            action={
              <Btn variant="tonal" onClick={check}>
                Check again
              </Btn>
            }
          />
        )}
        {u === "offline" && (
          <EmptyState
            icon={WifiOff}
            tone={4}
            title="No internet connection"
            body="Connect to Wi-Fi or mobile data to check. Billing keeps working offline."
            action={
              <Btn variant="tonal" icon={RefreshCw} onClick={check}>
                Try again
              </Btn>
            }
          />
        )}
        {u === "failed" && (
          <EmptyState
            icon={TriangleAlert}
            tone={4}
            title="Update failed"
            body="The download was interrupted and has been discarded. Your app and data are unchanged."
            action={
              <Btn icon={RefreshCw} onClick={() => set((x) => ({ ...x, update: "available" }))}>
                Retry
              </Btn>
            }
          />
        )}
        {u === "invalid" && (
          <EmptyState
            icon={TriangleAlert}
            tone={4}
            title="This update cannot be installed"
            body="The APK is damaged, unsigned, or made for a different Android version. Your current app and data are unchanged. Nothing is installed."
            action={
              <Btn variant="tonal" icon={RefreshCw} onClick={check}>
                Check again
              </Btn>
            }
          />
        )}
        {(u === "available" || u === "downloading" || u === "ready") && (
          <div className="anim-fade space-y-4">
            <div className="rounded-[26px] bg-primary-soft p-4 text-on-primary-soft">
              <div className="flex items-center justify-between">
                <p className="text-[17px] font-semibold">Version 1.1.0 available</p>
                <Chip tone="neutral">8.4 MB</Chip>
              </div>
              <p className="mt-0.5 text-[12.5px] opacity-80">Installed 1.0 → available 1.1.0</p>
              <p className="text-[12.5px] opacity-80">Released 5 Dec 2025 · optional</p>
            </div>
            <Card>
              <p className="mb-2 text-[13px] font-bold">What's new</p>
              <ul className="list-disc space-y-1.5 pl-5 text-[13.5px] text-ink-2">
                <li>Quantity offers now show on product pills</li>
                <li>Faster search for stores with 1,000+ items</li>
                <li>80 mm printer alignment fixes</li>
                <li>Hindi translations improved</li>
              </ul>
            </Card>
            {u === "downloading" && (
              <Card className="space-y-2">
                <div className="tnum flex justify-between text-[13px] font-semibold">
                  <span>Downloading…</span>
                  <span>{((s.updateProgress / 100) * 8.4).toFixed(1)} / 8.4 MB</span>
                </div>
                <Progress value={s.updateProgress} />
                <Btn
                  variant="text"
                  size="sm"
                  onClick={() => set((x) => ({ ...x, update: "available", updateProgress: 0 }))}
                >
                  Cancel download
                </Btn>
              </Card>
            )}
            {u === "available" && (
              <Btn size="lg" full icon={Download} onClick={() => nav.dialog("updateDownload")}>
                Download update
              </Btn>
            )}
            {u === "ready" && (
              <Btn size="lg" full icon={CircleCheck} onClick={() => nav.dialog("updateInstall")}>
                Install update
              </Btn>
            )}
            <p className="text-center text-[12px] text-ink-3">
              Your products, bills and settings are kept.
            </p>
          </div>
        )}
      </div>
    </Screen>
  );
}

function UpdateDownload() {
  const { s, set, nav } = useApp();
  return (
    <Dialog
      icon={Download}
      tone="primary"
      title="Download 8.4 MB?"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Not now
          </Btn>
          <Btn
            onClick={() =>
              set((x) => ({ ...x, update: "downloading", updateProgress: 4, dialog: null }))
            }
          >
            Download
          </Btn>
        </>
      }
    >
      {s.online
        ? "Version 1.1.0 will download from GitHub. Use Wi-Fi to save mobile data."
        : "You are offline."}
    </Dialog>
  );
}

function UpdateInstall() {
  const { set, nav } = useApp();
  return (
    <Dialog
      icon={Smartphone}
      tone="primary"
      title="Install URbill 1.1.0?"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Later
          </Btn>
          <Btn
            onClick={() => {
              set((x) => ({ ...x, update: "latest", dialog: null }));
              nav.toast("Android installer opened");
            }}
          >
            Install
          </Btn>
        </>
      }
    >
      Android will ask you to confirm the installation. The app restarts after installing; your data
      stays safe.
    </Dialog>
  );
}

/* ---------------- Barcode & Scanner settings ---------------- */
function BarcodeSettings() {
  const { s, set, nav } = useApp();
  const bc = s.barcode;
  const up = (patch: Partial<typeof bc>) => set((x) => ({ ...x, barcode: { ...x.barcode, ...patch } }));
  const withCodes = s.products.filter((p) => p.barcodes?.length);
  return (
    <Screen header={<TopBar title="Barcode & Scanner" sub={bc.enabled ? "Barcode Billing on" : "Barcode Billing off"} onBack={nav.pop} />}>
      <div className="space-y-4 px-3 pt-3">
        <Group footer={bc.enabled ? "The centre button shows a scanner on Billing, History and Statistics. On Items it changes to Plus." : "All four tabs stay equally spaced. Saved barcodes are not removed."}>
          <Row icon={ScanBarcode} iconBg="var(--p-mint)" title="Barcode Billing" sub="Scan products into the current bill" trailing={<Toggle on={bc.enabled} label="Barcode Billing" onChange={(v) => up({ enabled: v })} />} />
          {bc.enabled && (
            <div className="anim-fade">
              <Row icon={Repeat} title="Continuous scanning" sub="Keep the camera open after each item" trailing={<Toggle on={bc.continuous} label="Continuous scanning" onChange={(v) => up({ continuous: v })} />} />
              <Row icon={Volume2} title="Sound after a scan" trailing={<Toggle on={bc.sound} label="Sound" onChange={(v) => up({ sound: v })} />} />
              <Row icon={Vibrate} title="Vibration after a scan" trailing={<Toggle on={bc.vibrate} label="Vibration" onChange={(v) => up({ vibrate: v })} />} />
            </div>
          )}
        </Group>
        <Btn variant="outline" size="lg" full icon={ScanBarcode} onClick={() => nav.openScanner("assign")}>Open test scanner</Btn>
        <p className="px-1 text-[12px] font-semibold tracking-[0.05em] text-ink-3 uppercase">Barcodes on items</p>
        <div className="space-y-2">
          {withCodes.length ? withCodes.map((p) => (
            <button key={p.id} type="button" onClick={() => nav.push("editor", { id: p.id, focus: "barcode" })} className="press flex w-full items-center gap-3 rounded-[20px] bg-surface p-3 text-left shadow-e1">
              <span className="min-w-0 flex-1"><span className="block truncate text-[14px] font-medium">{p.name}</span><span className="tnum block truncate font-mono text-[11.5px] text-ink-3">{p.barcodes!.join(" · ")}</span></span>
              <ChevronRight size={17} className="text-ink-3" />
            </button>
          )) : <p className="px-2 text-[12.5px] text-ink-3">No barcodes yet. Add them in the product editor.</p>}
        </div>
        <Note icon={ScanBarcode}>Camera scanning is simulated in this prototype. The native Android app will use CameraX and ML Kit and work fully offline.</Note>
      </div>
    </Screen>
  );
}

/* ---------------- Receipt & printing settings ---------------- */
function ReceiptPrefs() {
  const { s, set, nav } = useApp();
  return (
    <Screen header={<TopBar title="Receipt & Printing" onBack={nav.pop} />}>
      <div className="space-y-4 px-3 pt-3">
        <p className="px-1 text-[12px] font-semibold tracking-[0.05em] text-ink-3 uppercase">Template</p>
        <div className="grid grid-cols-3 gap-2">
          {(["modern", "minimal", "thermal"] as const).map((t) => (
            <button key={t} type="button" onClick={() => set((x) => ({ ...x, receiptTemplate: t }))} className={cx("press overflow-hidden rounded-[18px] bg-surface p-1.5 text-left shadow-e1", s.receiptTemplate === t && "ring-[2.5px] ring-primary")}>
              <span className="block h-20 overflow-hidden rounded-[12px] bg-white p-2 text-[#202420]">
                {t === "modern" && <><span className="block h-4 rounded-[3px] bg-[#E0EDC9]" /><span className="mt-1 block h-1 w-3/4 rounded-full bg-[#202420]/70" /><span className="mt-1 block h-1 w-1/2 rounded-full bg-[#202420]/25" /><span className="mt-2 block h-1 w-full rounded-full bg-[#202420]/15" /><span className="mt-1 block h-1 w-full rounded-full bg-[#202420]/15" /><span className="mt-1.5 ml-auto block h-1.5 w-1/2 rounded-full bg-[#202420]/70" /></>}
                {t === "minimal" && <><span className="block h-1 w-1/2 rounded-full bg-[#202420]/70" /><span className="mt-1 block h-1 w-1/3 rounded-full bg-[#202420]/25" /><span className="mt-3 block h-px w-full bg-[#202420]/40" /><span className="mt-2 block h-1 w-full rounded-full bg-[#202420]/15" /><span className="mt-1 block h-1 w-full rounded-full bg-[#202420]/15" /><span className="mt-2 ml-auto block h-1 w-1/2 rounded-full bg-[#202420]/60" /></>}
                {t === "thermal" && <span className="block font-mono text-[7px] leading-tight"><span className="block text-center font-bold">SHOP</span><span className="mt-1 block border-t border-dashed border-black/50 pt-1">Bill 1049</span><span className="mt-1 block">Chicken 2 kg</span><span className="block">Milk 2</span><span className="mt-1 block border-t border-dashed border-black/50 pt-1 text-center font-bold">₹548</span></span>}
              </span>
              <span className="mt-1 block px-1 text-[11.5px] font-medium capitalize">{t}</span>
            </button>
          ))}
        </div>
        <p className="px-1 text-[12px] font-semibold tracking-[0.05em] text-ink-3 uppercase">Paper size</p>
        <div className="flex flex-wrap gap-2">
          {(["a4", "a5", "58", "80"] as const).map((v) => (
            <Choice key={v} active={s.paper === v} onClick={() => set((x) => ({ ...x, paper: v }))}>{v === "a4" ? "A4" : v === "a5" ? "A5" : `${v} mm`}</Choice>
          ))}
        </div>
        <Btn variant="outline" size="lg" full icon={ReceiptText} onClick={() => nav.push("receipt", { no: s.bills[0]?.no })}>Preview receipt</Btn>

        <Group title="Branding on receipts">
          <Row icon={ImageIcon} iconBg="var(--p-lavender)" title="Store logo" sub={s.store.logo ? "Logo saved" : "No logo yet"} onClick={() => nav.sheet("logoPick")} trailing={<Toggle on={s.showLogo} label="Show logo" onChange={(v) => set((x) => ({ ...x, showLogo: v }))} />} />
          <Row icon={PenLine} iconBg="var(--p-peach)" title="Signature" sub={s.signature ? "Saved" : "Optional · draw or upload"} onClick={() => nav.push("signature")} trailing={<Toggle on={s.showSignature} label="Show signature" onChange={(v) => set((x) => ({ ...x, showSignature: v && !!x.signature }))} />} />
          {s.showSignature && (
            <div className="anim-fade"><Row icon={Check} title="Paid receipts only" sub="Signature appears under the PAID stamp" trailing={<Toggle on={s.signaturePaidOnly} label="Paid receipts only" onChange={(v) => set((x) => ({ ...x, signaturePaidOnly: v }))} />} /></div>
          )}
          <Row icon={ReceiptText} title="Show thank-you footer" trailing={<Toggle on={s.showReceiptFooter} label="Show footer" onChange={(v) => set((x) => ({ ...x, showReceiptFooter: v }))} />} />
        </Group>
        <Field label="Receipt footer message" value={s.thanks} onChange={(v) => set((x) => ({ ...x, thanks: v }))} multiline hint="Leave empty to hide the footer. The receipt stays white in every theme." />
        <Row icon={Printer} iconBg="var(--p-pink)" title="Printer" sub={s.printer.connected ? s.printer.name : "Not connected"} onClick={() => nav.push("set-printer")} trailing={chev} />
      </div>
    </Screen>
  );
}

/* ---------------- Data & Storage ---------------- */
function DataStorage() {
  const { s, set, nav } = useApp();
  const sampleIds = ["chicken", "fish", "milk", "tomato", "carrot", "rice", "egg", "bread", "legpiece", "sardine", "onion", "atta", "oil", "banana", "cola", "tea", "potato", "choco", "rusk", "water"];
  const sampleCount = s.products.filter((p) => sampleIds.includes(p.id)).length;
  return (
    <Screen header={<TopBar title="Data & Storage" sub="Everything stays on this phone" onBack={nav.pop} />}>
      <div className="space-y-4 px-3 pt-3">
        <Group title="Bills">
          <Row icon={Archive} iconBg="var(--p-lavender)" title="Archived Bills" sub={`${s.bills.filter((b) => b.archived).length} bills · included in statistics`} onClick={() => nav.push("archived")} trailing={chev} />
          <Row icon={FileDown} iconBg="var(--p-yellow)" title="Export History" sub="JSON, CSV, XLSX, PDF report, ZIP" onClick={() => nav.push("histExport")} trailing={chev} />
          <Row icon={FileUp} iconBg="var(--p-yellow)" title="Import History" sub="Preview, map columns, skip duplicates" onClick={() => nav.push("histImport")} trailing={chev} />
        </Group>
        <Group title="Products">
          <Row icon={FileSpreadsheet} iconBg="var(--p-mint)" title="Product import & export" sub="CSV or XLSX · template available" trailing={<div className="flex gap-1"><Btn size="sm" variant="tonal" onClick={() => nav.sheet("productIO")}>Open</Btn></div>} />
          <Row icon={Sparkles} iconBg="var(--p-peach)" title="Sample catalogue" sub={`${sampleCount} sample items · ${s.sampleMode ? "demo active" : "real billing"}`} />
          <div className="px-4 pb-3">
            <div className="flex items-center justify-between py-2">
              <div><p className="text-[13px] font-medium">Keep samples when starting real billing</p><p className="text-[11.5px] text-ink-3">They stay normal products you can edit or delete.</p></div>
              <Toggle on={s.keepSamples} label="Keep samples" onChange={(v) => set((x) => ({ ...x, keepSamples: v }))} />
            </div>
            <div className="flex gap-2">
              <Btn variant="dangerTonal" size="sm" icon={Trash2} onClick={() => set((x) => ({ ...x, products: x.products.filter((p) => !sampleIds.includes(p.id)), sampleMode: false }))}>Clear Sample Items</Btn>
              <Btn variant="tonal" size="sm" icon={RotateCcw} onClick={() => nav.push("samples")}>Restore samples</Btn>
            </div>
          </div>
        </Group>
        {s.sampleMode && (
          <Note tone="amber" icon={Sparkles}>
            You are exploring the demonstration shop. Sample bills carry a <b>Demo</b> label. Start real billing in the sample screen to keep your books clean.
            <div className="mt-2"><Btn size="sm" variant="dangerTonal" onClick={() => set((x) => ({ ...x, bills: x.bills.filter((b) => !b.demo) }))}>Remove demo bills</Btn></div>
          </Note>
        )}
        <Group title="Storage">
          <Row icon={HardDrive} iconBg="var(--p-blue)" title="Local storage used" sub="12.4 MB · photos, bills, settings" />
          <Row icon={WifiOff} iconBg="var(--p-coral)" title="Offline" sub="No server copy. Back up regularly." />
        </Group>
        <Note icon={Shield}>URbill does not upload your bills. Backup files go only to the folder or cloud account you choose.</Note>
      </div>
    </Screen>
  );
}

/* ---------------- Tutorials ---------------- */
function Tutorials() {
  const { s, set, nav } = useApp();
  return (
    <Screen header={<TopBar title="Tutorials" sub={`${s.tutorialsSeen.length} of ${TUTORIALS.length} completed`} onBack={nav.pop} />}>
      <div className="space-y-3 px-3 pt-3">
        <Note icon={BookOpen}>Short demonstrations only. Skip anytime, or replay a tutorial here. No long mandatory tour.</Note>
        {TUTORIALS.map((t) => {
          const seen = s.tutorialsSeen.includes(t.id);
          return (
            <div key={t.id} className="rounded-[22px] bg-surface p-3.5 shadow-e1">
              <div className="flex items-start gap-3">
                <div className="min-w-0 flex-1">
                  <p className="text-[14.5px] font-medium">{t.title}</p>
                  <p className="text-[12px] text-ink-3">{t.sub} · {t.steps.length} step{t.steps.length > 1 ? "s" : ""}</p>
                </div>
                {seen && <Chip tone="green">Done</Chip>}
              </div>
              <div className="mt-2 flex gap-2">
                <Btn size="sm" variant={seen ? "outline" : "primary"} onClick={() => set((x) => ({ ...x, tutorial: t.id }))}>Replay</Btn>
                {seen && <Btn size="sm" variant="text" onClick={() => set((x) => ({ ...x, tutorialsSeen: x.tutorialsSeen.filter((k) => k !== t.id) }))}>Mark unseen</Btn>}
              </div>
            </div>
          );
        })}
        <Btn variant="outline" full onClick={() => set((x) => ({ ...x, tutorialsSeen: [] }))}>Replay Tutorials from start</Btn>
      </div>
    </Screen>
  );
}

/* ---------------- Announcements ---------------- */
function Announcements() {
  const { s, set, nav } = useApp();
  const [type, setType] = useState("All");
  const [loading, setLoading] = useState(false);
  const [offline, setOffline] = useState(false);
  const list = ANNOUNCEMENTS.filter((a) => !s.announcementsCleared.includes(a.id) && (type === "All" || a.type === type));
  const unread = unreadAnnouncements(s.announcementsRead, s.announcementsCleared).length;
  const reload = () => {
    setLoading(true);
    window.setTimeout(() => setLoading(false), 900);
  };
  return (
    <Screen
      header={<TopBar title="Announcements" sub={unread ? `${unread} unread · from SNSR` : "All read · from SNSR"} onBack={nav.pop} />}
    >
      <div className="space-y-3 px-3 pt-3">
        <div className="flex items-center gap-2">
          <IconBtn icon={RefreshCw} label="Refresh announcements" size={42} onClick={reload} />
          <span className="flex-1" />
          <Btn size="sm" variant="tonal" onClick={() => set((x) => ({ ...x, announcementsRead: ANNOUNCEMENTS.map((a) => a.id) }))}>Mark all read</Btn>
        </div>
        <div className="no-scrollbar flex gap-2 overflow-x-auto">
          {["All", "Update", "Notice", "Tips", "Important"].map((t) => (
            <Choice key={t} active={type === t} onClick={() => setType(t)}>{t}</Choice>
          ))}
        </div>
        {offline && (
          <Note tone="amber" icon={WifiOff}>You are offline. Announcements were loaded earlier and are kept on this phone. New ones need internet.</Note>
        )}
        {loading ? (
          <div className="space-y-2">{[0, 1, 2].map((i) => <div key={i} className="skeleton h-28 rounded-[22px]" />)}</div>
        ) : !list.length ? (
          <EmptyState
            icon={Bell}
            tone={2}
            title={type === "All" ? "No announcements" : "No announcements here"}
            body={type === "All" ? "You cleared all announcements. New notices from SNSR will appear here." : "Nothing matches this type. Try All."}
            action={type === "All" ? undefined : <Btn variant="tonal" onClick={() => setType("All")}>Show all</Btn>}
          />
        ) : (
          list.map((a) => {
            const read = s.announcementsRead.includes(a.id);
            return (
              <div key={a.id} className={cx("rounded-[22px] p-3.5 shadow-e1", read ? "bg-surface" : "bg-primary-soft")}>
                <div className="flex items-start gap-2">
                  <span className={cx("grid h-9 w-9 shrink-0 place-items-center rounded-full", a.priority === "High" ? "bg-danger-soft text-danger" : "bg-surface-2 text-ink-2")}><Bell size={17} /></span>
                  <div className="min-w-0 flex-1">
                    <p className="text-[14.5px] font-medium">{a.title}</p>
                    <p className="text-[11.5px] text-ink-3">{a.date} · SNSR</p>
                  </div>
                  <div className="flex shrink-0 items-center gap-1">
                    {!read && <span className="h-2 w-2 rounded-full bg-danger" />}
                    <button
                      type="button"
                      aria-label={`Clear ${a.title}`}
                      onClick={() => {
                        set((x) => ({ ...x, announcementsCleared: [...new Set([...x.announcementsCleared, a.id])] }));
                        nav.toast("Announcement cleared", "Undo", () =>
                          set((x) => ({ ...x, announcementsCleared: x.announcementsCleared.filter((id) => id !== a.id) })),
                        );
                      }}
                      className="-mt-1 -mr-1 grid h-8 w-8 place-items-center rounded-full text-ink-3 transition-colors hover:bg-surface-2 hover:text-ink"
                    >
                      <X size={16} />
                    </button>
                  </div>
                </div>
                <p className="mt-2 text-[12.5px] leading-snug text-ink-2">{a.message}</p>
                <div className="mt-2 flex flex-wrap items-center gap-1.5">
                  <Chip tone={a.type === "Important" ? "red" : a.type === "Update" ? "blue" : "neutral"}>{a.type}</Chip>
                  <Chip tone={a.priority === "High" ? "amber" : "neutral"}>{a.priority} priority</Chip>
                </div>
                <div className="mt-2 flex gap-2">
                  {!read && <Btn size="sm" onClick={() => set((x) => ({ ...x, announcementsRead: [...new Set([...x.announcementsRead, a.id])] }))}>Got it</Btn>}
                  {a.update && <Btn size="sm" variant="tonal" onClick={() => nav.push("update")}>View Update</Btn>}
                  {read && <span className="self-center text-[11.5px] font-medium text-ink-3">Acknowledged</span>}
                </div>
              </div>
            );
          })
        )}
        <button type="button" onClick={() => setOffline((v) => !v)} className="mx-auto block text-[11px] text-ink-3 underline">
          Prototype: {offline ? "hide" : "show"} offline state
        </button>
      </div>
    </Screen>
  );
}

/* ---------------- Product import & export sheet ---------------- */
function ProductIO() {
  const { nav } = useApp();
  return (
    <Sheet title="Product import & export" sub="CSV or XLSX · templates available">
      <div className="space-y-2">
        {[
          ["Export products", "CSV with name, price, unit, category, barcode", FileSpreadsheet],
          ["Download template", "Blank CSV with the correct columns", FileText],
          ["Import products", "Preview each row before saving", FileUp],
        ].map(([title, sub, I]) => {
          const Icon = I as typeof FileText;
          return (
            <button key={title as string} type="button" onClick={() => nav.toast(`${title} · simulated in the prototype`)} className="press flex w-full items-center gap-3 rounded-[20px] bg-surface p-3 text-left shadow-e1">
              <span className="grid h-10 w-10 place-items-center rounded-full bg-surface-2"><Icon size={18} /></span>
              <span className="min-w-0 flex-1"><span className="block text-[14px] font-medium">{title as string}</span><span className="block text-[11.5px] text-ink-3">{sub as string}</span></span>
              {chev}
            </button>
          );
        })}
      </div>
      <Note icon={FileText}>Import validates prices, units and duplicate barcodes before saving. These actions are simulated here.</Note>
    </Sheet>
  );
}

export const screens = {
  settings: SettingsScreen,
  "set-store": StoreInfo,
  "set-appearance": Appearance,
  "set-payments": Payments,
  "set-bill": BillPrefs,
  "set-printer": PrinterScreen,
  "set-backup": Backup,
  "set-language": Language,
  "set-barcode": BarcodeSettings,
  "set-receipt": ReceiptPrefs,
  "set-data": DataStorage,
  "set-tutorials": Tutorials,
  announcements: Announcements,
  about: About,
  update: Update,
};

export const sheets = { productIO: ProductIO };
export const dialogs = { updateDownload: UpdateDownload, updateInstall: UpdateInstall };
