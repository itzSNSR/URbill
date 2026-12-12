import { useEffect, useMemo, useState, type ComponentType, type MutableRefObject } from "react";
import { BatteryFull, Signal, Wifi, WifiOff } from "lucide-react";
import { ACCENTS, AppCtx, type AppState, useApp } from "./state";
import { BottomNav, SCANNER_LIFT, Snackbar, cx } from "./ui";
import * as Onb from "./screens/Onboarding";
import * as Bil from "./screens/Billing";
import * as Itm from "./screens/Items";
import * as Chk from "./screens/Checkout";
import * as His from "./screens/History";
import * as Sal from "./screens/Sales";
import * as Set from "./screens/Settings";
import * as Scn from "./screens/Scanner";
import * as Rcp from "./screens/Receipts";
import * as HistIO from "./screens/HistoryIO";
import { TutorialOverlay } from "./Tutorial";

type Reg = Record<string, ComponentType<{ p?: any }>>;
const MODS = [Onb, Bil, Itm, Chk, His, Sal, Set, Scn, Rcp, HistIO] as unknown as {
  screens?: Reg;
  sheets?: Reg;
  dialogs?: Reg;
  tabs?: Reg;
}[];
const SCREENS: Reg = Object.assign({}, ...MODS.map((m) => m.screens ?? {}));
const SHEETS: Reg = Object.assign({}, ...MODS.map((m) => m.sheets ?? {}));
const DIALOGS: Reg = Object.assign({}, ...MODS.map((m) => m.dialogs ?? {}));
const TABS: Reg = Object.assign({}, ...MODS.map((m) => m.tabs ?? {}));

export interface PhoneApi {
  set: (fn: (s: AppState) => AppState) => void;
  load: (s: AppState) => void;
  back: () => void;
  get: () => AppState;
}

function StatusBar({ online }: { online: boolean }) {
  return (
    <div className="pointer-events-none absolute inset-x-0 top-0 z-[60] flex h-9 items-center justify-between px-6 text-[13px] font-semibold text-ink">
      <span className="tnum">9:41</span>
      <span className="absolute left-1/2 top-2.5 h-5 w-5 -translate-x-1/2 rounded-full bg-black" />
      <span className="flex items-center gap-1.5">
        <Signal size={14} strokeWidth={2.5} />
        {online ? <Wifi size={14} strokeWidth={2.5} /> : <WifiOff size={14} strokeWidth={2.5} />}
        <BatteryFull size={18} strokeWidth={2} />
      </span>
    </div>
  );
}

function Router() {
  const { s, nav } = useApp();
  const top = s.stack[s.stack.length - 1];
  // Every navigation destination remains available in both barcode modes.
  const tabId = s.tab;
  const Tab = TABS[tabId];
  const Top = top ? SCREENS[top.type] : null;
  const SheetC = s.sheet ? SHEETS[s.sheet.type] : null;
  const DialogC = s.dialog ? DIALOGS[s.dialog.type] : null;
  const fullscreen = top && ["splash", "welcome", "setup", "restore"].includes(top.type);
  return (
    <>
      {!fullscreen && Tab && (
        <div className={cx("absolute inset-0", Top && "invisible")}>
          <Tab />
        </div>
      )}
      {!Top && !fullscreen && (
        <div className="absolute inset-x-0 bottom-6 z-30">
          <BottomNav
            active={tabId}
            onChange={nav.tab}
            barcode={s.barcode.enabled}
            onScan={() => nav.openScanner("bill")}
            onAdd={() => nav.push("editor")}
          />
        </div>
      )}
      {Top && (
        <div key={s.stack.length + top.type} className="anim-slide absolute inset-0 z-20">
          <Top p={top.p} />
        </div>
      )}
      {SheetC && <SheetC key={s.sheet!.type} p={s.sheet!.p} />}
      {DialogC && <DialogC p={s.dialog!.p} />}
      {s.snack && (
        <div
          key={s.snack.id}
          className="absolute inset-x-4 z-[55]"
          style={{
            bottom: top
              ? top.type === "scanner"
                ? 250
                : 96
              : 104 + (s.barcode.enabled ? SCANNER_LIFT : 0),
          }}
        >
          <Snackbar
            msg={s.snack.msg}
            action={s.snack.action}
            onAction={() => {
              const undo = s.snack?.undo;
              if (undo) undo();
              else nav.back();
            }}
          />
        </div>
      )}
    </>
  );
}

export default function PhoneApp({
  initial,
  width = 393,
  height = 852,
  interactive = true,
  scale = 1,
  frame = true,
  api,
  onChange,
}: {
  initial: AppState;
  width?: number;
  height?: number;
  interactive?: boolean;
  scale?: number;
  frame?: boolean;
  api?: MutableRefObject<PhoneApi | null>;
  onChange?: (s: AppState) => void;
}) {
  const [s, setS] = useState(initial);
  useEffect(() => setS(initial), [initial]);
  useEffect(() => onChange?.(s), [s, onChange]);

  // The prototype remembers the theme and billing layout on this device.
  useEffect(() => {
    try {
      const theme = localStorage.getItem("urbill.theme");
      const layout = localStorage.getItem("urbill.layout");
      setS((x) => ({
        ...x,
        theme: theme === "light" || theme === "dark" || theme === "system" || theme === "amoled" ? theme : x.theme,
        layout: layout === "list" || layout === "grid" ? layout : x.layout,
      }));
    } catch {
      /* Storage is optional in the prototype. */
    }
  }, []);
  useEffect(() => {
    try {
      localStorage.setItem("urbill.theme", s.theme);
      localStorage.setItem("urbill.layout", s.layout);
    } catch {
      /* ignore */
    }
  }, [s.theme, s.layout]);

  useEffect(() => {
    if (!s.snack) return;
    const t = window.setTimeout(
      () => setS((x) => (x.snack?.id === s.snack?.id ? { ...x, snack: null } : x)),
      2800,
    );
    return () => window.clearTimeout(t);
  }, [s.snack]);

  const ctx = useMemo(() => ({ s, set: setS, interactive }), [s, interactive]);
  if (api)
    api.current = {
      set: setS,
      load: (n) => setS(n),
      back: () =>
        setS((x) =>
          x.dialog
            ? { ...x, dialog: null }
            : x.sheet
              ? { ...x, sheet: null }
              : x.searchOpen
                ? { ...x, searchOpen: false, search: "" }
                : x.stack.length
                  ? { ...x, stack: x.stack.slice(0, -1) }
                  : x.tab !== "billing"
                    ? { ...x, tab: "billing" }
                    : x,
        ),
      get: () => s,
    };

  const dark =
    s.theme === "dark" ||
    s.theme === "amoled" ||
    (s.theme === "system" &&
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-color-scheme: dark)").matches);
  const acc = ACCENTS[s.accent];
  const vars = {
    "--app-primary": dark ? acc.dark : acc.light,
    "--app-primary-soft": dark ? acc.softDark : acc.soft,
  } as React.CSSProperties;

  const screen = (
    <div
      className={cx(
        dark ? (s.theme === "amoled" ? "theme-dark theme-amoled" : "theme-dark") : "theme-light",
        "relative overflow-hidden bg-bg font-sans text-ink",
      )}
      style={{ width, height, ...vars, borderRadius: frame ? 40 : 0, isolation: "isolate" }}
    >
      <AppCtx.Provider value={ctx}>
        <StatusBar online={s.online} />
        <Router />
        <TutorialOverlay key={s.tutorial ?? "none"} />
        <div className="pointer-events-none absolute inset-x-0 bottom-2 z-[60] flex justify-center">
          <span className="h-1 w-28 rounded-full bg-ink/40" />
        </div>
      </AppCtx.Provider>
    </div>
  );

  const outerW = (width + (frame ? 20 : 0)) * scale;
  const outerH = (height + (frame ? 20 : 0)) * scale;
  return (
    <div style={{ width: outerW, height: outerH }} className="shrink-0">
      <div
        style={{
          transform: `scale(${scale})`,
          transformOrigin: "top left",
          width: width + (frame ? 20 : 0),
        }}
      >
        {frame ? (
          <div className="rounded-[50px] bg-[#1c1f1c] p-[10px] shadow-[0_30px_60px_-20px_rgba(20,30,20,0.45),0_0_0_1px_rgba(0,0,0,0.4)]">
            {screen}
          </div>
        ) : (
          screen
        )}
      </div>
    </div>
  );
}
