import { useRef, useState, type ReactNode } from "react";
import {
  ArrowLeft,
  Check,
  ChartColumn,
  History,
  LayoutGrid,
  List,
  Minus,
  Package,
  Plus,
  ReceiptText,
  Search,
  ScanBarcode,
  Star,
  X,
  type LucideIcon,
} from "lucide-react";
import { STATUS_META, type BillStatus, type PillColor, type Product, type Visual, fmtQty, inr, unitSuffix } from "./data";
import { type Tab, useApp } from "./state";

export const cx = (...c: (string | false | null | undefined)[]) => c.filter(Boolean).join(" ");

/* ---------- colour helpers ---------- */
export const pillBg = (c: PillColor) => (c.startsWith("#") ? c : `var(--p-${c})`);
const lum = (hex: string) => {
  const n = hex.replace("#", "");
  const [r, g, b] = [0, 2, 4]
    .map((i) => parseInt(n.slice(i, i + 2), 16) / 255)
    .map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};
export const pillInk = (c: PillColor) =>
  c.startsWith("#") ? (lum(c) > 0.33 ? "#202420" : "#FFFFFF") : "var(--app-ink)";
export const isHexValid = (h: string) => /^#[0-9a-fA-F]{6}$/.test(h);

/* ---------- long press ---------- */
export function useLongPress(onTap?: () => void, onLong?: () => void, ms = 420) {
  const t = useRef<number | null>(null);
  const fired = useRef(false);
  const clear = () => {
    if (t.current) window.clearTimeout(t.current);
    t.current = null;
  };
  return {
    onPointerDown: () => {
      fired.current = false;
      if (!onLong) return;
      t.current = window.setTimeout(() => {
        fired.current = true;
        navigator.vibrate?.(12);
        onLong();
      }, ms);
    },
    onPointerUp: clear,
    onPointerLeave: clear,
    onPointerCancel: clear,
    onClick: () => {
      if (fired.current) return;
      onTap?.();
    },
    onContextMenu: (e: React.MouseEvent) => {
      e.preventDefault();
      clear();
      if (onLong) {
        fired.current = true;
        onLong();
      }
    },
  };
}

/* ---------- buttons ---------- */
type BtnVariant = "primary" | "tonal" | "outline" | "text" | "danger" | "dangerTonal" | "surface";
const BTN: Record<BtnVariant, string> = {
  primary: "bg-primary text-on-primary shadow-e1 hover:brightness-105",
  tonal: "bg-primary-soft text-on-primary-soft",
  outline: "border border-line text-ink bg-transparent hover:bg-surface-2",
  text: "text-primary hover:bg-primary-soft/50",
  danger: "bg-danger text-surface",
  dangerTonal: "bg-danger-soft text-danger",
  surface: "bg-surface text-ink shadow-e1",
};
export function Btn({
  children,
  variant = "primary",
  size = "md",
  icon: I,
  trailing: T,
  full,
  disabled,
  onClick,
  className,
}: {
  children?: ReactNode;
  variant?: BtnVariant;
  size?: "sm" | "md" | "lg";
  icon?: LucideIcon;
  trailing?: LucideIcon;
  full?: boolean;
  disabled?: boolean;
  onClick?: () => void;
  className?: string;
}) {
  const sz =
    size === "lg"
      ? "h-14 px-6 text-[15px]"
      : size === "sm"
        ? "h-9 px-3.5 text-[13px]"
        : "h-12 px-5 text-[14px]";
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className={cx(
        "press inline-flex items-center justify-center gap-2 rounded-full font-semibold whitespace-nowrap select-none",
        sz,
        BTN[variant],
        full && "w-full",
        disabled && "opacity-40 pointer-events-none",
        className,
      )}
    >
      {I && <I size={size === "sm" ? 16 : 18} strokeWidth={2.2} />}
      {children}
      {T && <T size={18} strokeWidth={2.2} />}
    </button>
  );
}

export function IconBtn({
  icon: I,
  onClick,
  label,
  tone = "plain",
  size = 40,
  className,
}: {
  icon: LucideIcon;
  onClick?: () => void;
  label: string;
  tone?: "plain" | "soft" | "surface" | "primary" | "danger";
  size?: number;
  className?: string;
}) {
  const t = {
    plain: "text-ink hover:bg-surface-2",
    soft: "bg-surface-2 text-ink",
    surface: "bg-surface text-ink shadow-e1",
    primary: "bg-primary text-on-primary",
    danger: "bg-danger-soft text-danger",
  }[tone];
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      onClick={onClick}
      className={cx("press grid shrink-0 place-items-center rounded-full", t, className)}
      style={{ width: size, height: size, minWidth: size }}
    >
      <I size={Math.round(size * 0.48)} strokeWidth={2.1} />
    </button>
  );
}

/* ---------- visuals ---------- */
export function ProductVisual({
  v,
  size = 40,
  ring = true,
  name,
}: {
  v: Visual;
  size?: number;
  ring?: boolean;
  name?: string;
}) {
  if (v.kind === "emoji")
    return (
      <span
        className={cx(
          "grid shrink-0 place-items-center rounded-full",
          ring && "bg-white/55 dark:bg-black/15",
        )}
        style={{ width: size, height: size, fontSize: size * 0.56, lineHeight: 1 }}
        aria-hidden
      >
        {v.value}
      </span>
    );
  if (v.kind === "image")
    return (
      <img
        src={v.src}
        alt=""
        className="shrink-0 rounded-full object-cover ring-2 ring-white/60 dark:ring-black/20"
        style={{ width: size, height: size }}
      />
    );
  if (name)
    return (
      <span
        className="grid shrink-0 place-items-center rounded-full bg-black/5 text-[13px] font-bold dark:bg-white/10"
        style={{ width: size, height: size }}
      >
        {name
          .replace(/[^A-Za-z]/g, "")
          .slice(0, 2)
          .toUpperCase() || name.slice(0, 1)}
      </span>
    );
  return null;
}

export function StoreLogo({ v, size = 36 }: { v: Visual | null; size?: number }) {
  if (v) return <ProductVisual v={v} size={size} ring={false} />;
  return (
    <span
      className="grid shrink-0 place-items-center rounded-full bg-primary text-on-primary"
      style={{ width: size, height: size }}
    >
      <svg
        viewBox="0 0 24 24"
        width={size * 0.55}
        height={size * 0.55}
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      >
        <path d="M4 10.5 5.5 5h13L20 10.5" />
        <path d="M4 10.5a2.67 2.67 0 0 0 5.33 0 2.67 2.67 0 0 0 5.34 0 2.67 2.67 0 0 0 5.33 0" />
        <path d="M5.5 13v6h13v-6" />
        <path d="M10 19v-3.5h4V19" />
      </svg>
    </span>
  );
}

/* ---------- product pill ---------- */
export function ProductPill({
  p,
  badge,
  onTap,
  onLong,
  selected,
  className,
}: {
  p: Pick<Product, "name" | "price" | "unit" | "visual" | "color" | "customUnit">;
  badge?: string;
  onTap?: () => void;
  onLong?: () => void;
  selected?: boolean;
  className?: string;
}) {
  const lp = useLongPress(onTap, onLong);
  const hasVisual = p.visual.kind !== "none";
  return (
    <button
      type="button"
      {...lp}
      className={cx(
        "press relative flex min-h-[60px] w-full items-center gap-2.5 rounded-[30px] text-left shadow-e1 select-none",
        hasVisual ? "py-2 pr-4 pl-2" : "px-5 py-2",
        selected && "ring-2 ring-primary ring-offset-2 ring-offset-bg",
        className,
      )}
      style={{ background: pillBg(p.color), color: pillInk(p.color), WebkitTouchCallout: "none" }}
    >
      {hasVisual && <ProductVisual v={p.visual} size={44} />}
      <span className="min-w-0 flex-1">
        <span className="line-clamp-2 block text-[14px] leading-[1.2] font-semibold">{p.name}</span>
        <span className="tnum mt-0.5 block text-[13px] font-medium opacity-75">
          {p.unit === "open" ? "Open price" : `${inr(p.price)}${unitSuffix(p.unit, p.customUnit)}`}
        </span>
      </span>
      {badge && (
        <span className="tnum anim-pop absolute -top-1.5 right-2 rounded-full bg-primary px-2 py-0.5 text-[11px] font-bold text-on-primary shadow-e1">
          {badge}
        </span>
      )}
    </button>
  );
}

/* ---------- category pill ---------- */
export function CatPill({
  label,
  active,
  isDefault,
  onTap,
  onLong,
  icon: I,
  dashed,
}: {
  label?: string;
  active?: boolean;
  isDefault?: boolean;
  onTap?: () => void;
  onLong?: () => void;
  icon?: LucideIcon;
  dashed?: boolean;
}) {
  const lp = useLongPress(onTap, onLong);
  return (
    <button
      type="button"
      {...lp}
      aria-label={label ?? "Add category"}
      className={cx(
        "press flex h-10 shrink-0 items-center gap-1.5 rounded-full text-[14px] font-semibold whitespace-nowrap select-none",
        label ? "px-4" : "w-10 justify-center",
        active
          ? "bg-ink text-bg"
          : dashed
            ? "border-[1.5px] border-dashed border-ink-3 text-ink-2"
            : "bg-surface text-ink-2 shadow-e1",
      )}
    >
      {I && <I size={18} strokeWidth={2.3} />}
      {label}
      {isDefault && (
        <Star
          size={12}
          fill="currentColor"
          strokeWidth={0}
          className={active ? "text-yellow" : "text-warn"}
          aria-label="Default"
        />
      )}
    </button>
  );
}

/* ---------- floating top app bar ---------- */
export function TopBar({
  title,
  sub,
  onBack,
  lead,
  actions,
}: {
  title: ReactNode;
  sub?: ReactNode;
  onBack?: () => void;
  lead?: ReactNode;
  actions?: ReactNode;
}) {
  return (
    <div className="mx-3 flex h-14 items-center gap-1.5 rounded-full bg-surface pr-1.5 pl-1.5 shadow-e2">
      {onBack ? <IconBtn icon={ArrowLeft} label="Back" onClick={onBack} size={44} /> : lead}
      <div className={cx("min-w-0 flex-1", !onBack && !lead && "pl-3.5")}>
        <div className="truncate text-[16px] leading-tight font-bold tracking-[-0.01em]">
          {title}
        </div>
        {sub && <div className="truncate text-[12px] leading-tight text-ink-3">{sub}</div>}
      </div>
      {actions}
    </div>
  );
}

/* ---------- floating bottom navigation ---------- */
export const NAV: { id: Tab; label: string; icon: LucideIcon }[] = [
  { id: "billing", label: "Billing", icon: ReceiptText },
  { id: "items", label: "Items", icon: Package },
  { id: "history", label: "History", icon: History },
  { id: "sales", label: "Statistics", icon: ChartColumn },
];
/** Extra space the raised scanner needs above the capsule (bill bar, FABs, snackbars shift up by this). */
export const SCANNER_LIFT = 22;

export function ScanButton({
  onClick,
  size = 64,
  mode = "scan",
}: {
  onClick?: () => void;
  size?: number;
  /** Items replaces the scanner with a Plus action. */
  mode?: "scan" | "add";
}) {
  const I = mode === "add" ? Plus : ScanBarcode;
  return (
    <button
      type="button"
      onClick={() => {
        navigator.vibrate?.(10);
        onClick?.();
      }}
      aria-label={mode === "add" ? "Add item" : "Scan barcode"}
      title={mode === "add" ? "Add item" : "Scan barcode"}
      className="group relative grid place-items-center rounded-full bg-primary text-on-primary shadow-[0_10px_24px_-6px_color-mix(in_srgb,var(--app-primary)_60%,transparent),0_2px_6px_rgb(0_0_0/0.12)] ring-[5px] ring-bg transition-transform duration-150 ease-out active:scale-[0.92]"
      style={{ width: size, height: size }}
    >
      <span className="pointer-events-none absolute inset-[3px] rounded-full bg-gradient-to-b from-white/18 to-transparent" />
      <span className="pointer-events-none absolute inset-[9px] rounded-full border-[1.5px] border-on-primary/25" />
      <I key={mode} size={size * 0.42} strokeWidth={2.4} className="anim-pop relative" />
    </button>
  );
}

/**
 * Barcode OFF: four equally sized destinations; the active icon has a pill indicator.
 * Barcode ON: Billing + Items on the left, History + Statistics on the right.
 * Equal-width regions keep the scanner at the exact horizontal centre.
 */
export function BottomNav({
  active,
  onChange,
  barcode = false,
  onScan,
  onAdd,
}: {
  active: Tab;
  onChange: (t: Tab) => void;
  barcode?: boolean;
  onScan?: () => void;
  onAdd?: () => void;
}) {
  const { s } = useApp();
  const labelFor = (id: Tab, base: string) => {
    if (s.language === "en") return base;
    const dict = s.language === "ml"
      ? { billing: "ബിൽ", items: "സാധനങ്ങൾ", history: "ചരിത്രം", sales: "സ്ഥിതി" }
      : { billing: "बिल", items: "सामान", history: "इतिहास", sales: "आंकड़े" };
    return dict[id as keyof typeof dict] ?? base;
  };
  const item = ({ id, label: base, icon: I }: (typeof NAV)[number]) => {
    const label = labelFor(id, base);
    const on = id === active;
    return (
      <button
        key={id}
        type="button"
        onClick={() => onChange(id)}
        aria-label={label}
        aria-current={on ? "page" : undefined}
        className={cx(
          "press flex h-14 min-w-0 flex-1 flex-col items-center justify-center gap-0.5",
          on ? "text-on-primary-soft" : "text-ink-2",
        )}
      >
        <span
          className={cx(
            "grid h-8 place-items-center rounded-full transition-all duration-300",
            on ? "w-full max-w-14 bg-primary-soft" : "w-10",
          )}
        >
          <I size={21} strokeWidth={on ? 2.4 : 2} />
        </span>
        <span
          className={cx(
            "max-w-full truncate text-[10px] leading-none",
            on ? "font-bold text-ink" : "font-semibold",
          )}
        >
          {label}
        </span>
      </button>
    );
  };
  if (!barcode)
    return (
      <nav
        key="nav-off"
        className="anim-fade mx-4 flex h-16 items-center rounded-full bg-surface px-1 shadow-e3"
        aria-label="Main"
      >
        {NAV.map(item)}
      </nav>
    );
  return (
    <nav
      key="nav-on"
      className="anim-fade relative mx-4 grid h-16 grid-cols-[minmax(0,1fr)_76px_minmax(0,1fr)] items-center rounded-full bg-surface px-1 shadow-e3"
      aria-label="Main"
    >
      <div className="flex min-w-0 items-center">{NAV.slice(0, 2).map(item)}</div>
      <div>
                  <div className="absolute left-1/2 -translate-x-1/2" style={{ top: -SCANNER_LIFT }}>
            <ScanButton mode={active === "items" ? "add" : "scan"} onClick={active === "items" ? onAdd : onScan} />
          </div>
      </div>
      <div className="flex min-w-0 items-center">{NAV.slice(2).map(item)}</div>
    </nav>
  );
}

/* ---------- search ---------- */
export function SearchField({
  value,
  onChange,
  placeholder = "Search products",
  onFocus,
  autoFocus,
  trailing,
}: {
  value: string;
  onChange?: (v: string) => void;
  placeholder?: string;
  onFocus?: () => void;
  autoFocus?: boolean;
  trailing?: ReactNode;
}) {
  return (
    <label className="flex h-12 items-center gap-2.5 rounded-full bg-surface px-4 shadow-e1 focus-within:ring-2 focus-within:ring-primary">
      <Search size={19} className="shrink-0 text-ink-3" strokeWidth={2.2} />
      <input
        value={value}
        autoFocus={autoFocus}
        onFocus={onFocus}
        onChange={(e) => onChange?.(e.target.value)}
        placeholder={placeholder}
        className="h-full min-w-0 flex-1 bg-transparent text-[15px] text-ink outline-none placeholder:text-ink-3"
      />
      {value && onChange && (
        <button
          type="button"
          aria-label="Clear"
          onClick={() => onChange("")}
          className="grid h-8 w-8 place-items-center rounded-full text-ink-3 hover:bg-surface-2"
        >
          <X size={17} />
        </button>
      )}
      {trailing}
    </label>
  );
}

/* ---------- inputs ---------- */
export function Field({
  label,
  value,
  onChange,
  placeholder,
  prefix,
  suffix,
  hint,
  error,
  optional,
  inputMode,
  big,
  autoFocus,
  multiline,
  icon: I,
}: {
  label?: string;
  value: string;
  onChange?: (v: string) => void;
  placeholder?: string;
  prefix?: ReactNode;
  suffix?: ReactNode;
  hint?: ReactNode;
  error?: string | false;
  optional?: boolean;
  inputMode?: "decimal" | "numeric" | "tel" | "text" | "email";
  big?: boolean;
  autoFocus?: boolean;
  multiline?: boolean;
  icon?: LucideIcon;
}) {
  return (
    <label className="block">
      {label && (
        <span className="mb-1.5 flex items-center gap-1.5 px-1 text-[13px] font-semibold text-ink-2">
          {label}
          {optional && <span className="text-[11px] font-medium text-ink-3">Optional</span>}
        </span>
      )}
      <span
        className={cx(
          "flex items-center gap-2 rounded-[18px] border bg-surface px-4 transition-colors focus-within:border-primary focus-within:ring-1 focus-within:ring-primary",
          error ? "border-danger ring-1 ring-danger" : "border-line",
          big ? "h-16" : multiline ? "min-h-[76px] py-3" : "h-[52px]",
        )}
      >
        {I && <I size={18} className="shrink-0 text-ink-3" />}
        {prefix && (
          <span
            className={cx("shrink-0 font-semibold text-ink-2", big ? "text-[22px]" : "text-[15px]")}
          >
            {prefix}
          </span>
        )}
        {multiline ? (
          <textarea
            value={value}
            onChange={(e) => onChange?.(e.target.value)}
            placeholder={placeholder}
            rows={2}
            className="w-full resize-none bg-transparent text-[15px] text-ink outline-none placeholder:text-ink-3"
          />
        ) : (
          <input
            value={value}
            autoFocus={autoFocus}
            inputMode={inputMode}
            onChange={(e) => onChange?.(e.target.value)}
            placeholder={placeholder}
            className={cx(
              "tnum h-full w-full min-w-0 bg-transparent text-ink outline-none placeholder:text-ink-3",
              big ? "text-[24px] font-bold" : "text-[15px]",
            )}
          />
        )}
        {suffix && <span className="shrink-0 text-[14px] font-medium text-ink-3">{suffix}</span>}
      </span>
      {(error || hint) && (
        <span
          className={cx(
            "mt-1.5 block px-1 text-[12px] leading-snug",
            error ? "font-medium text-danger" : "text-ink-3",
          )}
        >
          {error || hint}
        </span>
      )}
    </label>
  );
}

export function Toggle({
  on,
  onChange,
  label,
}: {
  on: boolean;
  onChange?: (v: boolean) => void;
  label?: string;
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={on}
      aria-label={label}
      onClick={() => {
        navigator.vibrate?.(8);
        onChange?.(!on);
      }}
      className={cx(
        "relative h-8 w-[52px] shrink-0 rounded-full border-2 transition-colors duration-200",
        on ? "border-primary bg-primary" : "border-line bg-surface-3",
      )}
    >
      <span
        className={cx(
          "absolute top-1/2 grid -translate-y-1/2 place-items-center rounded-full transition-all duration-200",
          on ? "left-[22px] h-6 w-6 bg-on-primary text-primary" : "left-1 h-4 w-4 bg-ink-3",
        )}
      >
        {on && <Check size={14} strokeWidth={3} />}
      </span>
    </button>
  );
}

export function Checkbox({
  on,
  onChange,
  label,
}: {
  on: boolean;
  onChange?: (v: boolean) => void;
  label?: ReactNode;
}) {
  return (
    <button
      type="button"
      role="checkbox"
      aria-checked={on}
      onClick={() => onChange?.(!on)}
      className="flex min-h-12 items-center gap-3 text-left"
    >
      <span
        className={cx(
          "grid h-[22px] w-[22px] shrink-0 place-items-center rounded-[7px] border-2 transition-colors",
          on ? "border-primary bg-primary text-on-primary" : "border-ink-3",
        )}
      >
        {on && <Check size={15} strokeWidth={3.2} />}
      </span>
      {label && <span className="text-[14px] text-ink">{label}</span>}
    </button>
  );
}

export function Radio({
  on,
  onChange,
  label,
  sub,
}: {
  on: boolean;
  onChange?: () => void;
  label?: ReactNode;
  sub?: ReactNode;
}) {
  return (
    <button
      type="button"
      role="radio"
      aria-checked={on}
      onClick={onChange}
      className="flex min-h-12 w-full items-center gap-3 text-left"
    >
      <span
        className={cx(
          "grid h-[22px] w-[22px] shrink-0 place-items-center rounded-full border-2",
          on ? "border-primary" : "border-ink-3",
        )}
      >
        {on && <span className="anim-pop h-[11px] w-[11px] rounded-full bg-primary" />}
      </span>
      <span className="min-w-0 flex-1">
        <span className="block text-[14px] font-medium text-ink">{label}</span>
        {sub && <span className="block text-[12px] text-ink-3">{sub}</span>}
      </span>
    </button>
  );
}

export function QtyStepper({
  value,
  onDec,
  onInc,
  small,
}: {
  value: string;
  onDec?: () => void;
  onInc?: () => void;
  small?: boolean;
}) {
  const s = small ? 36 : 44;
  return (
    <div className="flex items-center rounded-full bg-surface-2 p-1">
      <button
        type="button"
        aria-label="Decrease"
        onClick={onDec}
        className="press grid place-items-center rounded-full bg-surface text-ink shadow-e1"
        style={{ width: s, height: s }}
      >
        <Minus size={small ? 16 : 18} strokeWidth={2.5} />
      </button>
      <span
        className={cx(
          "tnum px-2 text-center font-bold",
          small ? "min-w-[52px] text-[13px]" : "min-w-[64px] text-[15px]",
        )}
      >
        {value}
      </span>
      <button
        type="button"
        aria-label="Increase"
        onClick={onInc}
        className="press grid place-items-center rounded-full bg-primary text-on-primary shadow-e1"
        style={{ width: s, height: s }}
      >
        <Plus size={small ? 16 : 18} strokeWidth={2.5} />
      </button>
    </div>
  );
}

export function Choice({
  active,
  onClick,
  children,
  className,
}: {
  active?: boolean;
  onClick?: () => void;
  children: ReactNode;
  className?: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cx(
        "press tnum flex h-10 shrink-0 items-center justify-center gap-1.5 rounded-full px-4 text-[14px] font-semibold whitespace-nowrap",
        active ? "bg-primary text-on-primary shadow-e1" : "bg-surface-2 text-ink",
        className,
      )}
    >
      {children}
    </button>
  );
}

export function Chip({
  tone = "neutral",
  children,
  icon: I,
}: {
  tone?: "green" | "amber" | "red" | "blue" | "neutral";
  children: ReactNode;
  icon?: LucideIcon;
}) {
  const t = {
    green: "bg-primary-soft text-on-primary-soft",
    amber: "bg-warn-soft text-warn",
    red: "bg-danger-soft text-danger",
    blue: "bg-info-soft text-info",
    neutral: "bg-surface-2 text-ink-2",
  }[tone];
  return (
    <span
      className={cx(
        "inline-flex h-6 items-center gap-1 rounded-full px-2.5 text-[11.5px] font-bold whitespace-nowrap",
        t,
      )}
    >
      {I && <I size={13} strokeWidth={2.5} />}
      {children}
    </span>
  );
}

/* ---------- lists & cards ---------- */
export function Card({
  children,
  className,
  pad = true,
}: {
  children: ReactNode;
  className?: string;
  pad?: boolean;
}) {
  return (
    <div className={cx("rounded-[24px] bg-surface shadow-e1", pad && "p-4", className)}>
      {children}
    </div>
  );
}

export function Group({
  title,
  children,
  footer,
}: {
  title?: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  return (
    <section>
      {title && (
        <h3 className="mb-2 px-4 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">
          {title}
        </h3>
      )}
      <div className="overflow-hidden rounded-[24px] bg-surface shadow-e1">{children}</div>
      {footer && <p className="mt-2 px-4 text-[12px] leading-snug text-ink-3">{footer}</p>}
    </section>
  );
}

export function Row({
  icon: I,
  iconBg = "var(--app-surface-2)",
  title,
  sub,
  trailing,
  onClick,
  danger,
  lead,
}: {
  icon?: LucideIcon;
  iconBg?: string;
  title: ReactNode;
  sub?: ReactNode;
  trailing?: ReactNode;
  onClick?: () => void;
  danger?: boolean;
  lead?: ReactNode;
}) {
  const Tag = onClick ? "button" : "div";
  return (
    <Tag
      type={onClick ? "button" : undefined}
      onClick={onClick}
      className={cx(
        "flex min-h-[60px] w-full items-center gap-3 px-4 py-2.5 text-left [&+&]:border-t [&+&]:border-line/70",
        onClick && "transition-colors hover:bg-surface-2 active:bg-surface-3",
      )}
    >
      {lead}
      {I && (
        <span
          className={cx(
            "grid h-10 w-10 shrink-0 place-items-center rounded-full",
            danger ? "bg-danger-soft text-danger" : "text-ink",
          )}
          style={danger ? undefined : { background: iconBg }}
        >
          <I size={19} strokeWidth={2.1} />
        </span>
      )}
      <span className="min-w-0 flex-1">
        <span
          className={cx(
            "block text-[15px] leading-snug font-semibold",
            danger ? "text-danger" : "text-ink",
          )}
        >
          {title}
        </span>
        {sub && <span className="block text-[12.5px] leading-snug text-ink-3">{sub}</span>}
      </span>
      {trailing}
    </Tag>
  );
}

/* ---------- overlays ---------- */
export function Sheet({
  title,
  sub,
  children,
  footer,
  onClose,
  lead,
  tall,
}: {
  title?: ReactNode;
  sub?: ReactNode;
  children: ReactNode;
  footer?: ReactNode;
  onClose?: () => void;
  lead?: ReactNode;
  tall?: boolean;
}) {
  const { nav } = useApp();
  const close = onClose ?? nav.closeSheet;
  return (
    <div className="absolute inset-0 z-40 flex flex-col justify-end">
      <button
        type="button"
        aria-label="Close"
        className="anim-fade absolute inset-0 bg-scrim"
        onClick={close}
      />
      <div
        role="dialog"
        className={cx(
          "anim-sheet relative flex flex-col rounded-t-[32px] bg-bg shadow-e3",
          tall ? "h-[88%]" : "max-h-[90%]",
        )}
      >
        <div className="flex justify-center pt-2.5 pb-1">
          <span className="h-1 w-9 rounded-full bg-ink-3/50" />
        </div>
        {title && (
          <div className="flex items-center gap-3 px-5 pt-1 pb-3">
            {lead}
            <div className="min-w-0 flex-1">
              <h2 className="truncate text-[18px] leading-tight font-bold tracking-[-0.01em]">
                {title}
              </h2>
              {sub && <p className="mt-0.5 text-[13px] text-ink-3">{sub}</p>}
            </div>
            <IconBtn icon={X} label="Close" tone="soft" size={36} onClick={close} />
          </div>
        )}
        <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-5 pb-4">{children}</div>
        {footer && <div className="border-t border-line/60 bg-bg px-5 pt-3 pb-8">{footer}</div>}
        {!footer && <div className="h-6" />}
      </div>
    </div>
  );
}

export function Dialog({
  icon: I,
  tone = "neutral",
  title,
  children,
  actions,
  onClose,
}: {
  icon?: LucideIcon;
  tone?: "neutral" | "danger" | "primary" | "warn";
  title: ReactNode;
  children?: ReactNode;
  actions: ReactNode;
  onClose?: () => void;
}) {
  const { nav } = useApp();
  const t = {
    neutral: "bg-surface-2 text-ink",
    danger: "bg-danger-soft text-danger",
    primary: "bg-primary-soft text-on-primary-soft",
    warn: "bg-warn-soft text-warn",
  }[tone];
  return (
    <div className="absolute inset-0 z-50 grid place-items-center px-6">
      <button
        type="button"
        aria-label="Dismiss"
        className="anim-fade absolute inset-0 bg-scrim"
        onClick={onClose ?? nav.closeDialog}
      />
      <div
        role="alertdialog"
        className="anim-pop relative w-full rounded-[28px] bg-surface p-6 shadow-e3"
      >
        {I && (
          <span className={cx("mx-auto mb-4 grid h-12 w-12 place-items-center rounded-full", t)}>
            <I size={24} strokeWidth={2.2} />
          </span>
        )}
        <h2
          className={cx(
            "text-[20px] leading-tight font-bold tracking-[-0.01em]",
            I && "text-center",
          )}
        >
          {title}
        </h2>
        {children && (
          <div className={cx("mt-2 text-[14px] leading-relaxed text-ink-2", I && "text-center")}>
            {children}
          </div>
        )}
        <div className="mt-6 flex flex-wrap justify-end gap-2">{actions}</div>
      </div>
    </div>
  );
}

export function Snackbar({
  msg,
  action,
  onAction,
}: {
  msg: string;
  action?: string;
  onAction?: () => void;
}) {
  return (
    <div className="anim-pop flex min-h-12 items-center gap-3 rounded-[18px] bg-ink py-2 pr-2 pl-4 text-[14px] text-bg shadow-e3">
      <span className="flex-1">{msg}</span>
      {action && (
        <button
          type="button"
          onClick={onAction}
          className="h-9 rounded-full px-3 font-bold text-primary-soft"
        >
          {action}
        </button>
      )}
    </div>
  );
}

/* ---------- flat illustrations ---------- */
const ILLUS_TONES = [
  "var(--p-mint)",
  "var(--p-peach)",
  "var(--p-lavender)",
  "var(--p-blue)",
  "var(--p-coral)",
  "var(--p-yellow)",
];
export function Illus({
  icon: I,
  tone = 0,
  size = 120,
  accent = "var(--app-primary)",
}: {
  icon: LucideIcon;
  tone?: number;
  size?: number;
  accent?: string;
}) {
  const bg = ILLUS_TONES[tone % ILLUS_TONES.length];
  const bg2 = ILLUS_TONES[(tone + 2) % ILLUS_TONES.length];
  return (
    <div className="relative mx-auto" style={{ width: size, height: size }} aria-hidden>
      <svg viewBox="0 0 120 120" className="absolute inset-0 h-full w-full">
        <path d="M60 8c26 0 50 18 50 48s-20 56-52 56S10 90 10 60 34 8 60 8Z" fill={bg} />
        <circle cx="98" cy="24" r="7" fill={bg2} />
        <circle cx="18" cy="96" r="5" fill={bg2} />
        <path d="M24 26l2 5 5 2-5 2-2 5-2-5-5-2 5-2z" fill={accent} opacity=".5" />
      </svg>
      <div className="absolute inset-0 grid place-items-center">
        <div
          className="grid place-items-center rounded-[22px] bg-surface shadow-e2"
          style={{ width: size * 0.46, height: size * 0.46, color: accent }}
        >
          <I size={size * 0.24} strokeWidth={1.9} />
        </div>
      </div>
    </div>
  );
}

export function EmptyState({
  icon,
  tone,
  title,
  body,
  action,
  compact,
}: {
  icon: LucideIcon;
  tone?: number;
  title: string;
  body?: ReactNode;
  action?: ReactNode;
  compact?: boolean;
}) {
  return (
    <div className={cx("flex flex-col items-center px-6 text-center", compact ? "py-6" : "py-10")}>
      <Illus icon={icon} tone={tone} size={compact ? 92 : 120} />
      <h3 className="mt-4 text-[17px] font-bold">{title}</h3>
      {body && (
        <p className="mt-1.5 max-w-[280px] text-[14px] leading-relaxed text-ink-2">{body}</p>
      )}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function Spinner({ size = 22 }: { size?: number }) {
  return (
    <span
      className="inline-block rounded-full border-[3px] border-primary-soft border-t-primary"
      style={{ width: size, height: size, animation: "spin 0.8s linear infinite" }}
      aria-label="Loading"
    />
  );
}

export function Progress({ value }: { value: number }) {
  return (
    <div className="h-2 w-full overflow-hidden rounded-full bg-surface-3">
      <div
        className="h-full rounded-full bg-primary transition-all duration-500"
        style={{ width: `${value}%` }}
      />
    </div>
  );
}

export function Note({
  children,
  tone = "blue",
  icon: I,
}: {
  children: ReactNode;
  tone?: "blue" | "amber" | "red" | "green";
  icon?: LucideIcon;
}) {
  const t = {
    blue: "bg-info-soft text-info",
    amber: "bg-warn-soft text-warn",
    red: "bg-danger-soft text-danger",
    green: "bg-primary-soft text-on-primary-soft",
  }[tone];
  return (
    <div className={cx("flex gap-2.5 rounded-[18px] px-4 py-3 text-[13px] leading-snug", t)}>
      {I && <I size={18} className="mt-px shrink-0" strokeWidth={2.2} />}
      <div className="min-w-0 flex-1">{children}</div>
    </div>
  );
}

export function GithubMark({ size = 18 }: { size?: number }) {
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} fill="currentColor" aria-hidden>
      <path d="M12 .5a11.5 11.5 0 0 0-3.64 22.41c.58.1.79-.25.79-.56v-2c-3.2.7-3.88-1.37-3.88-1.37-.53-1.33-1.28-1.69-1.28-1.69-1.05-.71.08-.7.08-.7 1.16.08 1.77 1.19 1.77 1.19 1.03 1.77 2.7 1.26 3.36.96.1-.75.4-1.26.73-1.55-2.55-.29-5.24-1.28-5.24-5.68 0-1.26.45-2.28 1.19-3.09-.12-.29-.52-1.46.11-3.05 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.78 0c2.2-1.49 3.17-1.18 3.17-1.18.63 1.59.23 2.76.11 3.05.74.81 1.19 1.83 1.19 3.09 0 4.41-2.7 5.38-5.26 5.67.41.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.56A11.5 11.5 0 0 0 12 .5Z" />
    </svg>
  );
}

/* ---------- billing layout switch ---------- */
export function LayoutSwitch({ value, onChange }: { value: "list" | "grid"; onChange: (v: "list" | "grid") => void }) {
  return (
    <div className="flex h-10 shrink-0 items-center rounded-full bg-surface p-1 shadow-e1" role="radiogroup" aria-label="Billing layout">
      {([
        ["list", List, "List"],
        ["grid", LayoutGrid, "Grid"],
      ] as const).map(([k, I, label]) => (
        <button
          key={k}
          type="button"
          role="radio"
          aria-checked={value === k}
          onClick={() => onChange(k)}
          className={cx(
            "press flex h-8 items-center gap-1 rounded-full px-2.5 text-[12px] font-semibold",
            value === k ? "bg-primary-soft text-on-primary-soft" : "text-ink-3",
          )}
        >
          <I size={15} strokeWidth={2.4} />
          {label}
        </button>
      ))}
    </div>
  );
}

/* ---------- billing product card ---------- */
export function ProductTile({
  p,
  qty,
  layout,
  onTap,
  onPlus,
  onMinus,
  onLong,
  demo,
}: {
  p: Pick<Product, "name" | "price" | "unit" | "customUnit" | "visual" | "color">;
  qty: number;
  layout: "list" | "grid";
  onTap?: () => void;
  onPlus?: () => void;
  onMinus?: () => void;
  onLong?: () => void;
  demo?: boolean;
}) {
  const lp = useLongPress(onTap, onLong);
  const ink = pillInk(p.color);
  const shown = qty > 0 ? fmtQty(qty, p.unit, p.customUnit).replace("× ", "") : "0";
  const unitTxt = p.unit === "pc" || p.unit === "open" ? "" : `/${p.customUnit || p.unit}`;
  const ctrl = (
    <span className="flex shrink-0 items-center gap-1 rounded-full p-0.5" style={{ background: "color-mix(in srgb, currentColor 12%, transparent)" }} onClick={(e) => e.stopPropagation()}>
      <button
        type="button"
        aria-label={`Reduce ${p.name}`}
        onClick={onMinus}
        disabled={qty <= 0}
        className={cx("press grid h-8 w-8 place-items-center rounded-full", qty <= 0 ? "opacity-30" : "bg-white/55 dark:bg-black/25")}
      >
        <Minus size={15} strokeWidth={2.8} />
      </button>
      <button type="button" aria-label={`Edit quantity of ${p.name}`} onClick={onTap} className="tnum min-w-9 px-0.5 text-center text-[12.5px] font-bold whitespace-nowrap">
        {shown}
      </button>
      <button type="button" aria-label={`Add ${p.name}`} onClick={onPlus} className="press grid h-8 w-8 place-items-center rounded-full bg-primary text-on-primary shadow-e1">
        <Plus size={15} strokeWidth={2.8} />
      </button>
    </span>
  );
  if (layout === "list")
    return (
      <div
        {...lp}
        role="button"
        tabIndex={0}
        className={cx("press relative flex min-h-[68px] w-full items-center gap-2.5 rounded-[24px] py-2 pr-2 pl-2 text-left shadow-e1 select-none", qty > 0 && "ring-2 ring-primary/55")}
        style={{ background: pillBg(p.color), color: ink, WebkitTouchCallout: "none" }}
      >
        <ProductVisual v={p.visual} size={48} name={p.name} />
        <span className="min-w-0 flex-1">
          <span className="line-clamp-2 block text-[14px] leading-[1.2] font-medium">{p.name}</span>
          <span className="tnum mt-0.5 flex items-center gap-1.5 text-[12.5px] font-medium opacity-75">
            {p.unit === "open" ? "Open price" : `${inr(p.price)}${unitTxt}`}
            {demo && <span className="rounded-full bg-black/10 px-1.5 py-px text-[9.5px] font-bold tracking-wide uppercase">Demo</span>}
          </span>
        </span>
        {ctrl}
      </div>
    );
  return (
    <div
      {...lp}
      role="button"
      tabIndex={0}
      className={cx("press relative flex min-h-[164px] flex-col gap-1.5 rounded-[26px] p-3 text-left shadow-e1 select-none", qty > 0 && "ring-2 ring-primary/55")}
      style={{ background: pillBg(p.color), color: ink, WebkitTouchCallout: "none" }}
    >
      <div className="flex items-start justify-between">
        <ProductVisual v={p.visual} size={48} name={p.name} />
        {demo && <span className="rounded-full bg-black/10 px-1.5 py-0.5 text-[9.5px] font-bold tracking-wide uppercase">Demo</span>}
      </div>
      <span className="line-clamp-2 text-[14px] leading-[1.2] font-medium">{p.name}</span>
      <span className="tnum text-[12.5px] font-medium opacity-75">{p.unit === "open" ? "Open price" : `${inr(p.price)}${unitTxt}`}</span>
      <span className="mt-auto pt-1">{ctrl}</span>
    </div>
  );
}

/* ---------- payment status stamp ---------- */
export function StatusStamp({ status, size = "md" }: { status: BillStatus; size?: "sm" | "md" | "lg" }) {
  const m = STATUS_META[status];
  const tone: Record<string, string> = {
    green: "border-[#2E7D4F] text-[#1B6B3C] bg-[#EAF6EE]",
    amber: "border-[#B7791F] text-[#8A5A00] bg-[#FFF6DC]",
    blue: "border-[#2F6FB0] text-[#22548A] bg-[#EAF3FF]",
    purple: "border-[#7E57C2] text-[#5E3A9E] bg-[#F3EDFF]",
    grey: "border-[#8A9187] text-[#5C635A] bg-[#F1F3EF]",
    red: "border-[#C0392B] text-[#9B2C1F] bg-[#FDECEA]",
  };
  const cls = tone[m.tone] ?? tone.grey;
  const sizes = size === "lg" ? "px-3 py-1 text-[13px] tracking-[0.14em]" : size === "sm" ? "px-2 py-0.5 text-[9.5px] tracking-[0.12em]" : "px-2.5 py-1 text-[11px] tracking-[0.14em]";
  return (
    <span className={cx("inline-flex -rotate-2 items-center gap-1.5 rounded-[7px] border-[1.5px] font-bold uppercase", cls, sizes)}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      {m.label}
    </span>
  );
}

/* ---------- swipe-to-reveal row ---------- */
export function SwipeRow({
  children,
  actions,
  className,
}: {
  children: ReactNode;
  actions: { label: string; icon: LucideIcon; onClick: () => void; tone?: "primary" | "warn" | "danger" }[];
  className?: string;
}) {
  const [open, setOpen] = useState(false);
  const [dx, setDx] = useState(0);
  const start = useRef<{ x: number; y: number; dragging: boolean } | null>(null);
  const width = actions.length * 82;
  const offset = open ? -width : 0;
  const shift = Math.max(-width, Math.min(0, offset + dx));
  return (
    <div className={cx("relative overflow-hidden rounded-[24px]", className)}>
      <div className="absolute inset-y-0 right-0 flex" aria-hidden={!open}>
        {actions.map(({ label, icon: I, onClick, tone = "primary" }) => (
          <button
            key={label}
            type="button"
            tabIndex={open ? 0 : -1}
            onClick={() => {
              setOpen(false);
              setDx(0);
              onClick();
            }}
            className={cx(
              "flex w-[82px] flex-col items-center justify-center gap-1 text-[10.5px] font-semibold",
              tone === "danger" ? "bg-danger text-white" : tone === "warn" ? "bg-warn text-white" : "bg-primary text-on-primary",
            )}
          >
            <I size={18} />
            {label}
          </button>
        ))}
      </div>
      <div
        className="relative z-10 bg-surface transition-transform duration-200"
        style={{ transform: `translateX(${shift}px)`, touchAction: "pan-y" }}
        onPointerDown={(e) => (start.current = { x: e.clientX, y: e.clientY, dragging: false })}
        onPointerMove={(e) => {
          const st = start.current;
          if (!st) return;
          const mx = e.clientX - st.x;
          const my = e.clientY - st.y;
          if (!st.dragging && Math.abs(mx) > 12 && Math.abs(mx) > Math.abs(my) * 1.3) st.dragging = true;
          if (st.dragging) setDx(mx);
        }}
        onPointerUp={() => {
          const st = start.current;
          if (st?.dragging) {
            const next = offset + dx;
            setOpen(next < -width * 0.45);
          }
          setDx(0);
          start.current = null;
        }}
        onPointerCancel={() => {
          setDx(0);
          start.current = null;
        }}
      >
        {children}
      </div>
    </div>
  );
}

/* ---------- screen scaffold ---------- */
export const STATUS_H = 36;
export function Screen({
  header,
  children,
  footer,
  bottomPad = 24,
  className,
}: {
  header?: ReactNode;
  children: ReactNode;
  footer?: ReactNode;
  bottomPad?: number;
  className?: string;
}) {
  return (
    <div className={cx("absolute inset-0 flex flex-col bg-bg", className)}>
      <div className="shrink-0" style={{ paddingTop: STATUS_H + 6 }}>
        {header}
      </div>
      <div
        className="no-scrollbar min-h-0 flex-1 overflow-y-auto"
        style={{ paddingBottom: bottomPad }}
      >
        {children}
      </div>
      {footer && (
        <div className="shrink-0 border-t border-line/60 bg-bg px-4 pt-3 pb-7">{footer}</div>
      )}
    </div>
  );
}
