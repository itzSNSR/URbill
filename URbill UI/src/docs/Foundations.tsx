import {
  ReceiptText,
  Package,
  History,
  ChartColumn,
  Settings,
  Search,
  Plus,
  Minus,
  MoreVertical,
  ArrowLeft,
  ArrowRight,
  X,
  Check,
  Pencil,
  Trash2,
  GripVertical,
  Star,
  Tag,
  Sparkles,
  Image,
  Camera,
  Link,
  Globe,
  Palette,
  Banknote,
  Smartphone,
  Clock,
  QrCode,
  Eye,
  EyeOff,
  CircleCheck,
  Share2,
  MessageCircle,
  FileText,
  Printer,
  Download,
  Upload,
  CloudUpload,
  HardDrive,
  Lock,
  WifiOff,
  Bluetooth,
  RefreshCw,
  Sun,
  Moon,
  Monitor,
  Languages,
  User,
  CalendarDays,
  SlidersHorizontal,
  TriangleAlert,
  Info,
} from 'lucide-react'
import { Spec } from './Stage'

const CORE = [
  ['primary', '#246B50', '#8BD5B0', 'Buttons, active states, bill bar'],
  ['primary-soft', '#D4EAD9', '#1D4C39', 'Active nav capsule, tonal buttons'],
  ['bg', '#F7F8F5', '#101310', 'Screen background'],
  ['surface', '#FFFFFF', '#1A1E1A', 'Cards, bars, fields'],
  ['surface-2', '#EFF2EC', '#232823', 'Chips, steppers'],
  ['line', '#DCE1D7', '#353C34', 'Borders, dividers'],
  ['ink', '#202420', '#E6EAE3', 'Primary text'],
  ['ink-2', '#555D54', '#B2BAB0', 'Secondary text'],
  ['ink-3', '#7D857B', '#879085', 'Hints, captions'],
  ['danger', '#B3261E', '#FFB4AB', 'Destructive actions'],
  ['warn', '#8A5A00', '#F5C56B', 'Unpaid, offline, caution'],
  ['info', '#2A5EA8', '#A9C7FF', 'UPI, cloud, info notes'],
]
const PASTEL = [
  ['mint', '#E0EDC9', '#2B3A22'],
  ['blue', '#D6E8FF', '#1F3149'],
  ['lavender', '#E6DFFF', '#2D2846'],
  ['coral', '#FFDAD6', '#47231F'],
  ['peach', '#FFE4BF', '#45321A'],
  ['yellow', '#FFF0C2', '#403816'],
  ['pink', '#FFD8E4', '#452130'],
  ['neutral', '#FFFFFF', '#232823'],
]
const TYPE = [
  ['Amount XL', 40, 700, '-0.03em', '₹1,24,560.50', 'Payable amount, success'],
  ['Display', 28, 700, '-0.025em', 'Billing that feels like yours', 'Welcome headline'],
  ['Title', 20, 700, '-0.01em', 'Delete “Meat”?', 'Dialogs'],
  ['Headline', 18, 700, '-0.01em', 'Chicken · ₹160/kg', 'Sheet titles'],
  ['Bar title', 16, 700, '-0.01em', 'Royal Supermarket', 'Top app bar'],
  ['Body', 15, 400, '0', 'Products you add appear in All.', 'Rows, fields'],
  ['Pill name', 14, 600, '0', 'മത്തി Sardine · आटा Atta', 'Product pills'],
  ['Label', 13, 600, '0', 'Quick weight 1.5 kg', 'Chips, small buttons'],
  ['Caption', 12, 500, '0', 'Leave unticked to change this sale only', 'Helper text'],
  ['Overline', 12, 700, '0.06em', 'PAYMENT METHOD', 'Section labels'],
]
const ICONS = { ReceiptText, Package, History, ChartColumn, Settings, Search, Plus, Minus, MoreVertical, ArrowLeft, ArrowRight, X, Check, Pencil, Trash2, GripVertical, Star, Tag, Sparkles, Image, Camera, Link, Globe, Palette, Banknote, Smartphone, Clock, QrCode, Eye, EyeOff, CircleCheck, Share2, MessageCircle, FileText, Printer, Download, Upload, CloudUpload, HardDrive, Lock, WifiOff, Bluetooth, RefreshCw, Sun, Moon, Monitor, Languages, User, CalendarDays, SlidersHorizontal, TriangleAlert, Info }

export default function Foundations() {
  return (
    <div className="space-y-6">
      <Spec title="Colour roles · light & dark" sub="Semantic tokens. Components never use raw hex values; Compose maps these to a custom ColorScheme plus an extended palette. Contrast for ink on bg ≥ 13:1 in light and dark; ink-3 on surface ≥ 4.5:1.">
        <div className="grid grid-cols-2 gap-3 md:grid-cols-3 xl:grid-cols-4">
          {CORE.map(([n, l, d, u]) => (
            <div key={n} className="overflow-hidden rounded-[20px] ring-1 ring-black/5">
              <div className="flex h-16">
                <div className="flex-1" style={{ background: l }} />
                <div className="flex-1" style={{ background: d }} />
              </div>
              <div className="p-3">
                <p className="font-mono text-[12px] font-semibold">{n}</p>
                <p className="font-mono text-[11px] text-[#7d857b]">
                  {l} · {d}
                </p>
                <p className="mt-1 text-[12px] text-[#555d54]">{u}</p>
              </div>
            </div>
          ))}
        </div>
      </Spec>
      <Spec title="Pastel product palette" sub="Owner-selectable pill backgrounds. Dark theme swaps each pastel for a deep tone of the same hue so the pill stays recognisable while text stays light. Custom HEX colours are kept as-is and the text colour flips automatically (luminance threshold 0.33).">
        <div className="grid grid-cols-4 gap-3 md:grid-cols-8">
          {PASTEL.map(([n, l, d]) => (
            <div key={n}>
              <div className="flex h-24 flex-col overflow-hidden rounded-[22px] ring-1 ring-black/5">
                <div className="flex flex-1 items-center px-3 text-[13px] font-semibold text-[#202420]" style={{ background: l }}>
                  Aa
                </div>
                <div className="flex flex-1 items-center px-3 text-[13px] font-semibold text-[#E6EAE3]" style={{ background: d }}>
                  Aa
                </div>
              </div>
              <p className="mt-1.5 font-mono text-[11px] font-semibold">{n}</p>
              <p className="font-mono text-[10px] text-[#7d857b]">{l}</p>
            </div>
          ))}
        </div>
      </Spec>
      <Spec title="Typography · Inter + Noto Sans Malayalam / Devanagari" sub="Inter for Latin and numbers with tabular figures for every amount. Noto Sans fallbacks render Malayalam and Hindi product names at the same optical size. Respect Android font scale up to 200%; pills grow vertically and clamp names to two lines.">
        <div className="divide-y divide-black/5">
          {TYPE.map(([n, size, w, ls, ex, u]) => (
            <div key={n as string} className="grid grid-cols-[140px_1fr_200px] items-baseline gap-4 py-3">
              <div>
                <p className="text-[13px] font-semibold">{n}</p>
                <p className="font-mono text-[11px] text-[#7d857b]">
                  {size}/{w} · {ls}
                </p>
              </div>
              <p className="tnum truncate text-[#202420]" style={{ fontSize: size as number, fontWeight: w as number, letterSpacing: ls as string, textTransform: n === 'Overline' ? 'uppercase' : undefined }}>
                {ex}
              </p>
              <p className="text-[12px] text-[#555d54]">{u}</p>
            </div>
          ))}
        </div>
      </Spec>
      <div className="grid gap-6 lg:grid-cols-2">
        <Spec title="Spacing tokens" sub="4 dp base grid. Screen gutter 12 dp on tab screens, 16 dp on forms.">
          <div className="space-y-2">
            {[2, 4, 8, 10, 12, 16, 20, 24, 32].map((v) => (
              <div key={v} className="flex items-center gap-3">
                <span className="w-16 font-mono text-[12px]">space-{v}</span>
                <span className="h-3 rounded-full bg-[#246B50]" style={{ width: v * 6 }} />
                <span className="font-mono text-[11px] text-[#7d857b]">{v} dp</span>
              </div>
            ))}
          </div>
        </Spec>
        <Spec title="Corner radius tokens" sub="Pills everywhere; slightly softer corners for content cards.">
          <div className="grid grid-cols-4 gap-3">
            {[
              ['xs', 7, 'Checkbox'],
              ['md', 18, 'Text field'],
              ['lg', 22, 'Tile, chip card'],
              ['xl', 26, 'Card'],
              ['sheet', 32, 'Bottom sheet'],
              ['dialog', 28, 'Dialog'],
              ['pill', 30, 'Product pill'],
              ['full', 999, 'Bars, buttons'],
            ].map(([n, r, u]) => (
              <div key={n as string}>
                <div className="h-16 bg-[#E0EDC9]" style={{ borderRadius: Math.min(r as number, 32) }} />
                <p className="mt-1.5 font-mono text-[11px] font-semibold">
                  {n} · {r === 999 ? 'full' : `${r}`}
                </p>
                <p className="text-[11px] text-[#7d857b]">{u}</p>
              </div>
            ))}
          </div>
        </Spec>
        <Spec title="Elevation" sub="Subtle, warm-tinted shadows. Dark theme relies on surface tone steps instead of shadows.">
          <div className="grid grid-cols-3 gap-4 bg-[#F7F8F5] p-4">
            {[
              ['e1', 'var(--shadow-e1)', 'Pills, cards, fields'],
              ['e2', 'var(--shadow-e2)', 'Top bar, selected'],
              ['e3', 'var(--shadow-e3)', 'Bottom nav, bill bar, sheets'],
            ].map(([n, sh, u]) => (
              <div key={n} className="rounded-[22px] bg-white p-4" style={{ boxShadow: sh }}>
                <p className="font-mono text-[12px] font-bold">{n}</p>
                <p className="text-[11px] text-[#7d857b]">{u}</p>
              </div>
            ))}
          </div>
        </Spec>
        <Spec title="Motion & haptics" sub="Lightweight and quick. All motion respects Android “Remove animations”.">
          <table className="w-full text-[12.5px]">
            <tbody className="divide-y divide-black/5">
              {[
                ['Press', 'scale 0.96 · 120 ms', 'All tappables'],
                ['Sheet enter', 'translateY · 260 ms emphasized-decel', 'Bottom sheets'],
                ['Dialog / pop', 'scale 0.92→1 · 220 ms', 'Dialogs, badges'],
                ['Nav capsule', 'width + label fade · 300 ms', 'Bottom navigation'],
                ['Bill bar bump', 'scale 1.08 · 260 ms', 'Item added'],
                ['Haptic tick', '10 ms', 'Add to bill, toggle'],
                ['Haptic long', '12 ms', 'Long-press menus'],
              ].map(([a, b, c]) => (
                <tr key={a}>
                  <td className="py-2 font-semibold">{a}</td>
                  <td className="py-2 font-mono text-[11.5px] text-[#555d54]">{b}</td>
                  <td className="py-2 text-[#7d857b]">{c}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Spec>
      </div>
      <Spec title="Icon library" sub="Rounded 2 px stroke icons at 18–24 dp, always inside a 48 dp touch target. Prototype uses Lucide; map 1:1 to Material Symbols Rounded (weight 500) in Compose.">
        <div className="grid grid-cols-4 gap-2 sm:grid-cols-6 md:grid-cols-9 xl:grid-cols-13">
          {Object.entries(ICONS).map(([n, I]) => {
            return (
              <div key={n} className="flex flex-col items-center gap-1.5 rounded-[16px] bg-[#F7F8F5] py-3">
                <I size={22} strokeWidth={2} />
                <span className="w-full truncate px-1 text-center font-mono text-[9.5px] text-[#7d857b]">{n}</span>
              </div>
            )
          })}
        </div>
      </Spec>
    </div>
  )
}
