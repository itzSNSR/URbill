import { useEffect, useState } from 'react'
import {
  Archive,
  Check,
  Copy,
  ExternalLink,
  Globe,
  Image as ImageIcon,
  ImageOff,
  Images,
  Link,
  Package,
  Pencil,
  Plus,
  RefreshCw,
  MoreVertical,
  ScanBarcode,
  Settings,
  TriangleAlert,
  RotateCcw,
  RotateCw,
  Search,
  Sparkles,
  Trash2,
  WifiOff,
  X,
  ZoomIn,
} from 'lucide-react'
import {
  normBarcode,
  isWeighted,
  COLOR_HEX,
  COLOR_KEYS,
  UNIT_LABEL,
  autoTotal,
  inr,
  suggestEmojis,
  unitSuffix,
  type PillColor,
  type Product,
  type Unit,
  type Visual,
} from '../data'
import { type AppState, useApp } from '../state'
import { unreadAnnouncements } from '../announcements'
import {
  Btn,
  Checkbox,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  ProductPill,
  ProductVisual,
  Screen,
  SearchField,
  Sheet,
  Spinner,
  Toggle,
  TopBar,
  cx,
  isHexValid,
  pillBg,
  pillInk,
  STATUS_H,
} from '../ui'

/* ---------------- Items tab ---------------- */
function ItemsTab() {
  const { s, nav } = useApp()
  const [q, setQ] = useState('')
  const [cat, setCat] = useState('all')
  const [showArchived, setShowArchived] = useState(false)
  const archivedCount = s.products.filter((p) => p.archived).length
  const list = s.products.filter(
    (p) =>
      (showArchived || !p.archived) &&
      (p.name.toLowerCase().includes(q.toLowerCase()) || (s.barcode.enabled && !!q && !!p.barcodes?.some((b) => b.includes(q.trim())))) &&
      (cat === 'all' || p.cats.includes(cat)),
  )
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 space-y-2.5 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar
          title="Items"
          sub={`${s.products.length} products · ${s.categories.length - 1} categories`}
          actions={
            <span className="relative">
              <IconBtn icon={Settings} label="Settings" size={44} onClick={() => nav.openSettings()} />
              {unreadAnnouncements(s.announcementsRead, s.announcementsCleared).length > 0 && (
                <span className="pointer-events-none absolute top-2 right-2 h-2.5 w-2.5 rounded-full bg-danger ring-2 ring-surface" />
              )}
            </span>
          }
        />
        <div className="flex items-center gap-2 px-3">
          <div className="min-w-0 flex-1">
            <SearchField value={q} onChange={setQ} placeholder={s.barcode.enabled ? 'Search items or barcode' : 'Search items'} />
          </div>
          <button
            type="button"
            onClick={() => nav.push('editor')}
            className="press flex h-12 shrink-0 items-center gap-1.5 rounded-full bg-primary px-4 text-[13.5px] font-semibold text-on-primary shadow-e1"
          >
            <Plus size={17} strokeWidth={2.6} /> Add Item
          </button>
        </div>
        <div className="no-scrollbar flex gap-2 overflow-x-auto px-3">
          {s.categories.map((c) => (
            <Choice key={c.id} active={cat === c.id} onClick={() => setCat(c.id)}>
              {c.name}
              <span className="tnum text-[12px] opacity-70">{c.id === 'all' ? s.products.filter((p) => !p.archived).length : s.products.filter((p) => !p.archived && p.cats.includes(c.id)).length}</span>
            </Choice>
          ))}
          {archivedCount > 0 && (
            <Choice active={showArchived} onClick={() => setShowArchived((v) => !v)}>
              Archived <span className="tnum text-[12px] opacity-70">{archivedCount}</span>
            </Choice>
          )}
        </div>
      </div>
      <div className="no-scrollbar min-h-0 flex-1 space-y-2 overflow-y-auto px-3 pt-1 pb-[120px]">
        {!s.products.length ? (
          <EmptyState icon={Package} title="No products yet" body="Add products with a price, emoji or photo and a colour. They appear in All on the billing screen." action={<Btn icon={Plus} onClick={() => nav.push('editor')}>Add first item</Btn>} />
        ) : !list.length ? (
          <EmptyState icon={Package} tone={2} compact title="Nothing here" body="No products match this search or category." />
        ) : (
          list.map((p) => (
            <div key={p.id} className="flex items-center gap-3 rounded-[26px] bg-surface p-1.5 pr-1.5 shadow-e1">
              <button type="button" onClick={() => nav.push('editor', { id: p.id })} className="flex min-w-0 flex-1 items-center gap-3 text-left">
                <span className="relative grid h-14 w-14 shrink-0 place-items-center rounded-full" style={{ background: pillBg(p.color), color: pillInk(p.color) }}>
                  <ProductVisual v={p.visual} size={p.visual.kind === 'image' ? 56 : 40} ring={false} name={p.name} />
                </span>
                <span className="min-w-0 flex-1">
                  <span className="flex items-center gap-1.5">
                    <span className="truncate text-[15px] font-medium">{p.name}</span>
                    {p.archived && <span className="shrink-0 rounded-full bg-surface-2 px-1.5 py-0.5 text-[10px] font-semibold text-ink-3">Archived</span>}
                  </span>
                  <span className="tnum block text-[13px] text-ink-2">
                    {p.unit === 'open' ? 'Open price' : `${inr(p.price)}${unitSuffix(p.unit, p.customUnit) || ' each'}`}
                    {p.rules?.length ? <span className="ml-1.5 text-[11px] font-bold text-warn">· {p.rules.length} offers</span> : null}
                  </span>
                  <span className="mt-1 flex gap-1 overflow-hidden">
                    {p.cats.length ? (
                      p.cats.slice(0, 2).map((c) => (
                        <span key={c} className="rounded-full bg-surface-2 px-2 py-0.5 text-[11px] font-semibold text-ink-2">
                          {s.categories.find((k) => k.id === c)?.name}
                        </span>
                      ))
                    ) : (
                      <span className="text-[11px] text-ink-3">Only in All</span>
                    )}
                    {p.cats.length > 2 && <span className="text-[11px] text-ink-3">+{p.cats.length - 2}</span>}
                    {s.barcode.enabled && !!p.barcodes?.length && (
                      <span className="flex items-center gap-0.5 rounded-full bg-info-soft px-1.5 py-0.5 text-[11px] font-bold text-info" title={`${p.barcodes.length} barcode(s)`}>
                        <ScanBarcode size={11} /> {p.barcodes.length}
                      </span>
                    )}
                  </span>
                </span>
              </button>
              <IconBtn icon={MoreVertical} label={`Actions for ${p.name}`} size={44} onClick={() => nav.sheet('itemMenu', { id: p.id })} />
            </div>
          ))
        )}
      </div>
    </div>
  )
}

/* ---------------- Product editor ---------------- */
export interface Draft {
  id: string
  isNew: boolean
  name: string
  price: string
  unit: Unit
  customUnit: string
  cats: string[]
  visual: Visual
  color: PillColor
  advanced: boolean
  cost: string
  mrp: string
  rules: { qty: string; price: string }[]
  /** Kept even while Barcode Billing is off, so values return when it is re-enabled. */
  barcodes: string[]
  /** Barcodes the owner chose to move here from another product (resolved duplicates). */
  moves: string[]
}

export const draftFrom = (p?: Product, name = ''): Draft =>
  p
    ? {
        id: p.id,
        isNew: false,
        name: p.name,
        price: String(p.price),
        unit: p.unit,
        customUnit: p.customUnit ?? '',
        cats: p.cats,
        visual: p.visual,
        color: p.color,
        advanced: !!(p.rules?.length || !['pc', 'kg', 'L', 'dozen', 'packet'].includes(p.unit)),
        cost: p.cost ? String(p.cost) : '',
        mrp: p.mrp ? String(p.mrp) : '',
        rules: (p.rules ?? []).map((r) => ({ qty: String(r.qty), price: String(r.price) })),
        barcodes: p.barcodes ?? [],
        moves: [],
      }
    : { id: `p-${Date.now().toString(36)}`, isNew: true, name, price: '', unit: 'pc', customUnit: '', cats: [], visual: { kind: 'none' }, color: 'neutral', advanced: false, cost: '', mrp: '', rules: [], barcodes: [], moves: [] }

type Setter = (fn: (s: AppState) => AppState) => void
export const updateDraft = (set: Setter, fn: (d: Draft) => Partial<Draft>, popN = 0) =>
  set((x) => {
    const stack = x.stack.slice(0, x.stack.length - popN)
    const i = stack.map((o) => o.type).lastIndexOf('editor')
    if (i < 0) return x
    const cur = stack[i]
    const d: Draft = cur.p?.draft ?? draftFrom(x.products.find((k) => k.id === cur.p?.id))
    stack[i] = { ...cur, p: { ...cur.p, draft: { ...d, ...fn(d) } } }
    return { ...x, stack, sheet: null, dialog: null }
  })
export const patchDraft = (set: Setter, patch: Partial<Draft>, popN = 0) => updateDraft(set, () => patch, popN)
/** Adds a scanned code to the open editor draft, filling a blank barcode field first. */
export const addDraftBarcode = (set: Setter, code: string, popN = 0) =>
  updateDraft(set, (d) => (d.barcodes.includes(code) ? {} : { barcodes: [...d.barcodes.filter((b) => b.trim()), code] }), popN)

const ONLINE: Record<string, { src: string; style: 'photo' | 'flat'; label: string }[]> = {
  chicken: [
    { src: '/img/chicken.webp', style: 'photo', label: 'Curry cut' },
    { src: '/img/chicken-flat.webp', style: 'flat', label: 'Drumstick' },
    { src: '/img/chicken.webp', style: 'photo', label: 'Fresh' },
    { src: '/img/chicken-flat.webp', style: 'flat', label: 'Leg piece' },
  ],
  fish: [{ src: '/img/fish.webp', style: 'photo', label: 'Pomfret' }],
  tomato: [{ src: '/img/tomato.webp', style: 'photo', label: 'Tomatoes' }],
  bread: [{ src: '/img/bread.webp', style: 'photo', label: 'Loaf' }],
}
const onlineFor = (name: string) => {
  const n = name.toLowerCase()
  const k = Object.keys(ONLINE).find((k) => n.includes(k) || (n.length >= 3 && k.startsWith(n)))
  return k ? ONLINE[k] : [...ONLINE.tomato, ...ONLINE.bread, ...ONLINE.fish, ONLINE.chicken[1]]
}



/* ---------------- grouped Sell By selector ---------------- */
const SELL_GROUPS: { id: string; label: string; units: Unit[] }[] = [
  { id: 'item', label: 'Item', units: ['pc', 'packet', 'box', 'dozen', 'pair'] },
  { id: 'weight', label: 'Weight', units: ['kg', 'g', 'mg'] },
  { id: 'volume', label: 'Volume', units: ['L', 'ml'] },
  { id: 'length', label: 'Length', units: ['m', 'cm', 'ft'] },
  { id: 'time', label: 'Time', units: ['minute', 'hour', 'day'] },
  { id: 'custom', label: 'Custom', units: ['custom'] },
]
const unitGroup = (u: Unit) => SELL_GROUPS.find((g) => g.units.includes(u))?.id ?? 'item'
const unitWord = (u: Unit, custom: string) =>
  u === 'pc' ? 'piece' : u === 'custom' ? custom || 'unit' : u === 'dozen' ? 'dozen' : u === 'pair' ? 'pair' : u === 'open' ? 'item (open price)' : u

export function SellBySelector({
  unit,
  customUnit,
  onPick,
}: {
  unit: Unit
  customUnit: string
  onPick: (patch: { unit: Unit; customUnit?: string }) => void
}) {
  const [group, setGroup] = useState(unitGroup(unit))
  const active = SELL_GROUPS.find((g) => g.id === group) ?? SELL_GROUPS[0]
  return (
    <div className="rounded-[24px] bg-surface p-3 shadow-e1">
      <div className="mb-2 flex items-center justify-between px-1">
        <p className="text-[13px] font-semibold text-ink-2">Sell By</p>
        <span className="rounded-full bg-primary-soft px-2 py-0.5 text-[11px] font-semibold text-on-primary-soft">
          {unitWord(unit, customUnit)}
        </span>
      </div>
      <div className="no-scrollbar -mx-1 flex gap-1.5 overflow-x-auto px-1 pb-1">
        {SELL_GROUPS.map((g) => {
          const on = g.id === group
          const selectedHere = g.units.includes(unit)
          return (
            <button
              key={g.id}
              type="button"
              onClick={() => {
                setGroup(g.id)
                if (!g.units.includes(unit)) onPick({ unit: g.units[0] })
              }}
              className={cx(
                'press flex h-9 shrink-0 items-center gap-1 rounded-full px-3 text-[12.5px] font-semibold',
                on ? 'bg-ink text-bg' : 'bg-surface-2 text-ink-2',
              )}
            >
              {g.label}
              {selectedHere && <span className={cx('h-1.5 w-1.5 rounded-full', on ? 'bg-primary-soft' : 'bg-primary')} />}
            </button>
          )
        })}
      </div>
      <div className="no-scrollbar mt-1.5 flex gap-1.5 overflow-x-auto pb-1">
        {active.id === 'custom' ? (
          <>
            <button
              type="button"
              onClick={() => onPick({ unit: 'custom' })}
              className={cx('press h-9 shrink-0 rounded-full px-3 text-[12.5px] font-semibold', unit === 'custom' ? 'bg-primary text-on-primary' : 'bg-surface-2 text-ink-2')}
            >
              Your own unit
            </button>
            <button
              type="button"
              onClick={() => onPick({ unit: 'open' })}
              className={cx('press h-9 shrink-0 rounded-full px-3 text-[12.5px] font-semibold', unit === 'open' ? 'bg-primary text-on-primary' : 'bg-surface-2 text-ink-2')}
            >
              Open price
            </button>
          </>
        ) : (
          active.units.map((u) => (
            <button
              key={u}
              type="button"
              onClick={() => onPick({ unit: u })}
              className={cx(
                'press h-9 shrink-0 rounded-full px-3 text-[12.5px] font-semibold',
                unit === u ? 'bg-primary text-on-primary' : 'bg-surface-2 text-ink-2',
              )}
            >
              {u === 'pc' ? 'Piece' : u === 'L' ? 'Litre' : UNIT_LABEL[u]}
            </button>
          ))
        )}
      </div>
      {active.id === 'custom' && unit === 'custom' && (
        <div className="anim-fade mt-2">
          <Field label="Custom unit name" value={customUnit} onChange={(v) => onPick({ unit: 'custom', customUnit: v })} placeholder="e.g. bundle, plate, tray" />
        </div>
      )}
    </div>
  )
}

function SectionTitle({ n, title, sub, right }: { n?: string; title: string; sub?: string; right?: React.ReactNode }) {
  return (
    <div className="mb-2.5 flex items-end gap-2 px-1">
      <div className="flex-1">
        <h3 className="text-[14px] font-bold">
          {n && <span className="mr-1.5 text-ink-3">{n}</span>}
          {title}
        </h3>
        {sub && <p className="text-[12px] leading-snug text-ink-3">{sub}</p>}
      </div>
      {right}
    </div>
  )
}

function Editor({ p }: { p?: { id?: string; name?: string; draft?: Draft; focus?: string; errors?: boolean; fromScan?: string } }) {
  const { s, set, nav, act, interactive } = useApp()
  const existing = p?.id ? s.products.find((x) => x.id === p.id) : undefined
  const [d, setD] = useState<Draft>(p?.draft ?? draftFrom(existing, p?.name ?? ''))
  const [showErr, setShowErr] = useState(!!p?.errors)
  const [hexStr, setHexStr] = useState(d.color.startsWith('#') ? d.color : '')
  useEffect(() => {
    if (p?.draft && p.draft !== d) setD(p.draft)
  }, [p?.draft])
  const up = (patch: Partial<Draft>) => {
    const n = { ...d, ...patch }
    setD(n)
    patchDraft(set, n)
  }
  const scrollRef = (el: HTMLDivElement | null) => {
    if (!el || !p?.focus) return
    const target = el.querySelector<HTMLElement>(`[data-sec="${p.focus}"]`)
    if (target && !el.dataset.scrolled) {
      el.scrollTop = target.offsetTop - 8
      el.dataset.scrolled = '1'
    }
  }

  const priceN = Number(d.price)
  const nameErr = showErr && !d.name.trim() ? 'Enter a product name' : ''
  const priceErr = showErr && d.unit !== 'open' && !(priceN > 0) ? 'Enter a valid selling price, like 40 or 12.50' : ''
  const emojis = suggestEmojis(d.name)
  const online = onlineFor(d.name)
  const preview = { name: d.name || 'Product name', price: priceN || 0, unit: d.unit, customUnit: d.customUnit || 'unit', visual: d.visual, color: d.color }
  const imgState = s.online ? s.imagesState : 'offline'

  const [addToBill, setAddToBill] = useState(true)
  const codes = d.barcodes.map((b) => normBarcode(b))
  const dupOf = (code: string) => (code ? s.products.find((x) => x.id !== d.id && x.barcodes?.includes(code)) : undefined)
  const twice = (code: string, i: number) => !!code && codes.indexOf(code) !== i

  const save = () => {
    if (!d.name.trim() || (d.unit !== 'open' && !(priceN > 0))) return setShowErr(true)
    const clean = [...new Set(codes.filter(Boolean))]
    const conflict = clean.find((c) => dupOf(c) && !d.moves.includes(c))
    if (conflict) return nav.dialog('dupBarcode', { code: conflict, other: dupOf(conflict)!.name })
    const prod: Product = {
      id: d.id,
      name: d.name.trim(),
      price: priceN || 0,
      unit: d.unit,
      customUnit: d.customUnit || undefined,
      visual: d.visual,
      color: d.color,
      cats: d.cats,
      cost: Number(d.cost) || undefined,
      mrp: Number(d.mrp) || undefined,
      rules: d.advanced ? d.rules.filter((r) => Number(r.qty) > 0 && Number(r.price) > 0).map((r) => ({ qty: Number(r.qty), price: Number(r.price) })) : undefined,
      barcodes: clean.length ? clean : undefined,
    }
    const moved = d.moves.filter((c) => clean.includes(c))
    // A barcode may point to only one product: strip moved codes from their previous owner.
    if (moved.length) set((x) => ({ ...x, products: x.products.map((k) => (k.id === prod.id ? k : { ...k, barcodes: k.barcodes?.filter((c) => !moved.includes(c)) })) }))
    act.saveProduct(prod)
    if (p?.fromScan) {
      // Created from an unknown scan: return to the scanner and optionally bill it right away.
      set((x) => ({ ...x, stack: x.stack.slice(0, -1) }))
      if (addToBill) {
        if (isWeighted(prod.unit)) return nav.sheet('qty', { productId: prod.id, fromScan: p.fromScan })
        act.addToCart(prod)
        set((x) => ({ ...x, lastScan: { productId: prod.id, code: p.fromScan!, added: 1, inCart: 1, at: Date.now() } }))
      }
      nav.toast(addToBill ? `${prod.name} saved and added to bill` : `${prod.name} saved`)
      return
    }
    set((x) => ({ ...x, activeCat: 'all' }))
    nav.pop()
    nav.toast(d.isNew ? `${prod.name} added · now in All` : `${prod.name} updated`)
  }

  return (
    <Screen
      header={
        <TopBar
          title={d.isNew ? 'Add product' : 'Edit product'}
          sub={d.isNew ? 'Appears in All after saving' : d.name}
          onBack={nav.pop}
          actions={!d.isNew ? <IconBtn icon={Trash2} label="Delete product" size={44} className="text-danger" onClick={() => nav.dialog('productDelete', { id: d.id, fromEditor: true })} /> : undefined}
        />
      }
      footer={
        <>
          {p?.fromScan && (
            <div className="-mt-1 mb-1">
              <Checkbox on={addToBill} onChange={setAddToBill} label="Add to current bill after saving" />
            </div>
          )}
          <Btn size="lg" full icon={Check} onClick={save}>
            {d.isNew ? 'Save product' : 'Save changes'}
          </Btn>
        </>
      }
      bottomPad={8}
    >
      <div ref={scrollRef} className="no-scrollbar h-full space-y-6 overflow-y-auto px-4 pt-3 pb-6">
        {/* live preview */}
        <div className="rounded-[28px] bg-surface-2 p-3">
          <p className="mb-2 px-1 text-[11px] font-bold tracking-wider text-ink-3 uppercase">Live preview · billing pill</p>
          <div className="w-[60%]">
            <ProductPill p={preview} />
          </div>
        </div>

        <div className="space-y-3" data-sec="basic">
          <Field label="Product name" value={d.name} onChange={(v) => up({ name: v })} placeholder="e.g. Chicken, മത്തി, आटा" autoFocus={interactive && d.isNew && !p?.draft && !p?.name} error={nameErr} />
          <SellBySelector
            unit={d.unit}
            customUnit={d.customUnit}
            onPick={(patch) => up({ unit: patch.unit, customUnit: patch.customUnit ?? d.customUnit })}
          />
          <Field
            label={`Price per ${unitWord(d.unit, d.customUnit)}`}
            prefix="₹"
            value={d.unit === 'open' ? '' : d.price}
            onChange={(v) => up({ price: v.replace(/[^0-9.]/g, '') })}
            inputMode="decimal"
            placeholder={d.unit === 'open' ? 'Entered at billing' : '0'}
            suffix={d.unit === 'open' ? 'open price' : unitSuffix(d.unit, d.customUnit || 'unit') || 'each'}
            error={priceErr}
            hint={d.unit === 'hour' ? 'Example: ₹300 per hour for a service.' : d.unit === 'kg' ? 'Example: ₹160 per kg. Quantity can be 500 g, 2 kg or 1.5 kg.' : undefined}
          />
        </div>

        {s.barcode.enabled && (
          <div data-sec="barcode" className="anim-fade">
            <SectionTitle title="Barcodes" sub="Optional. Scan or type; leading zeroes are kept." />
            <div className="space-y-2">
              {(d.barcodes.length ? d.barcodes : ['']).map((b, i) => {
                const code = normBarcode(b)
                const other = dupOf(code)
                const moving = !!other && d.moves.includes(code)
                const dupHere = twice(code, i)
                const bad = (!!other && !moving) || dupHere
                return (
                  <div key={i}>
                    <div className="flex items-center gap-2">
                      <label className={cx('flex h-[52px] flex-1 items-center gap-2.5 rounded-full border bg-surface px-4 focus-within:border-primary', bad ? 'border-danger ring-1 ring-danger' : moving ? 'border-warn' : 'border-line')}>
                        <ScanBarcode size={18} className="shrink-0 text-ink-3" />
                        <input
                          value={b}
                          inputMode="numeric"
                          aria-label={`Barcode ${i + 1}`}
                          placeholder="e.g. 8901262010016"
                          onChange={(e) => {
                            const list = d.barcodes.length ? [...d.barcodes] : ['']
                            list[i] = e.target.value
                            up({ barcodes: list })
                          }}
                          className="tnum h-full min-w-0 flex-1 bg-transparent font-mono text-[15px] tracking-wide text-ink outline-none placeholder:font-sans placeholder:tracking-normal placeholder:text-ink-3"
                        />
                      </label>
                      {(d.barcodes.length > 1 || b) && <IconBtn icon={X} label={`Remove barcode ${i + 1}`} size={44} onClick={() => up({ barcodes: d.barcodes.filter((_, j) => j !== i), moves: d.moves.filter((c) => c !== code) })} />}
                    </div>
                    {other && !moving && (
                      <p className="mt-1.5 flex flex-wrap items-center gap-x-2 px-3 text-[12px] font-medium text-danger">
                        Already used by {other.name}.
                        <button type="button" className="font-bold underline" onClick={() => up({ moves: [...d.moves, code] })}>
                          Move it here
                        </button>
                      </p>
                    )}
                    {moving && (
                      <p className="mt-1.5 flex flex-wrap items-center gap-x-2 px-3 text-[12px] font-medium text-warn">
                        Will be removed from {other!.name} when you save.
                        <button type="button" className="font-bold underline" onClick={() => up({ moves: d.moves.filter((c) => c !== code) })}>
                          Undo
                        </button>
                      </p>
                    )}
                    {dupHere && <p className="mt-1.5 px-3 text-[12px] font-medium text-danger">This barcode is entered twice.</p>}
                  </div>
                )
              })}
            </div>
            <div className="mt-2.5 flex flex-wrap gap-2">
              <Btn variant="tonal" size="sm" icon={ScanBarcode} onClick={() => nav.openScanner('assign')}>
                Scan barcode
              </Btn>
              <Btn variant="text" size="sm" icon={Plus} onClick={() => up({ barcodes: [...(d.barcodes.length ? d.barcodes : ['']), ''] })}>
                Add another barcode
              </Btn>
            </div>
            <p className="mt-1 px-1 text-[11.5px] text-ink-3">Camera access is asked only when you tap Scan. Different pack sizes can share one item.</p>
          </div>
        )}

        <div data-sec="cats">
          <SectionTitle title="Categories" sub="Optional. Every product is always in All." />
          <div className="flex flex-wrap gap-2">
            {s.categories
              .filter((c) => c.id !== 'all')
              .map((c) => {
                const on = d.cats.includes(c.id)
                return (
                  <Choice key={c.id} active={on} onClick={() => up({ cats: on ? d.cats.filter((x) => x !== c.id) : [...d.cats, c.id] })}>
                    {on && <Check size={15} strokeWidth={3} />}
                    {c.name}
                  </Choice>
                )
              })}
          </div>
        </div>

        {/* Visual */}
        <div data-sec="emoji">
          <SectionTitle title="Product visual" sub="Optional. Suggestions follow the name you type." />
          <p className="mb-2 px-1 text-[12px] font-semibold text-ink-2">Suggested emojis · works offline</p>
          <div className="flex flex-wrap gap-2">
            {emojis.map((e) => {
              const on = d.visual.kind === 'emoji' && d.visual.value === e
              return (
                <button key={e} type="button" onClick={() => up({ visual: { kind: 'emoji', value: e } })} className={cx('press grid h-12 w-12 place-items-center rounded-full bg-surface text-[24px] shadow-e1', on && 'ring-[2.5px] ring-primary')}>
                  {e}
                </button>
              )
            })}
            <button type="button" onClick={() => up({ visual: { kind: 'none' } })} className={cx('press flex h-12 items-center gap-1.5 rounded-full bg-surface px-4 text-[13px] font-semibold text-ink-2 shadow-e1', d.visual.kind === 'none' && 'ring-[2.5px] ring-primary')}>
              Text only
            </button>
          </div>
        </div>

        <div data-sec="images">
          <div className="mb-2 flex items-center justify-between px-1">
            <p className="text-[12px] font-semibold text-ink-2">Suggested online images</p>
            {imgState === 'ok' && <span className="text-[11px] text-ink-3">Photos & 2D art</span>}
          </div>
          {imgState === 'loading' ? (
            <div className="flex gap-2">
              {[0, 1, 2, 3].map((i) => (
                <div key={i} className="skeleton h-[84px] w-[84px] shrink-0 rounded-[22px]" />
              ))}
            </div>
          ) : imgState === 'offline' ? (
            <Note tone="amber" icon={WifiOff}>
              <b>You're offline.</b> Online images will show when you reconnect. Emoji suggestions and gallery photos still work.
            </Note>
          ) : imgState === 'unavailable' ? (
            <div className="flex items-center gap-3 rounded-[20px] bg-surface p-3 shadow-e1">
              <ImageOff size={20} className="shrink-0 text-ink-3" />
              <p className="flex-1 text-[13px] leading-snug text-ink-2">Image suggestions are unavailable right now.</p>
              <Btn size="sm" variant="tonal" icon={RefreshCw} onClick={() => set((x) => ({ ...x, imagesState: 'ok' }))}>
                Retry
              </Btn>
            </div>
          ) : (
            <div className="no-scrollbar -mx-4 flex gap-2 overflow-x-auto px-4">
              {online.map((im, i) => {
                const on = d.visual.kind === 'image' && d.visual.src === im.src && i === online.findIndex((o) => o.src === im.src)
                return (
                  <button key={i} type="button" onClick={() => up({ visual: { kind: 'image', src: im.src, style: im.style } })} className={cx('press relative h-[84px] w-[84px] shrink-0 overflow-hidden rounded-[22px] bg-surface shadow-e1', on && 'ring-[3px] ring-primary')}>
                    <img src={im.src} alt={im.label} className="h-full w-full object-cover" />
                    <span className="absolute bottom-1.5 left-1.5 rounded-full bg-black/55 px-1.5 py-0.5 text-[10px] font-bold text-white">{im.style === 'flat' ? '2D' : 'Photo'}</span>
                    {on && (
                      <span className="absolute top-1.5 right-1.5 grid h-5 w-5 place-items-center rounded-full bg-primary text-on-primary">
                        <Check size={12} strokeWidth={3} />
                      </span>
                    )}
                  </button>
                )
              })}
              <button type="button" onClick={() => nav.sheet('imageMore', { name: d.name })} className="press flex h-[84px] w-[84px] shrink-0 flex-col items-center justify-center gap-1 rounded-[22px] border-2 border-dashed border-line text-[12px] font-semibold text-ink-2">
                <Images size={20} /> More
              </button>
            </div>
          )}
          <div className="no-scrollbar -mx-4 mt-3 flex gap-2 overflow-x-auto px-4">
            <Choice onClick={() => nav.sheet('imageSearch', { name: d.name })}>
              <Globe size={15} /> Search online
            </Choice>
            <Choice onClick={() => nav.sheet('imageUrl')}>
              <Link size={15} /> Image URL
            </Choice>
            <Choice onClick={() => nav.push('gallery')}>
              <ImageIcon size={15} /> Gallery
            </Choice>
            {d.visual.kind === 'image' && (
              <Choice onClick={() => up({ visual: { kind: 'none' } })}>
                <X size={15} /> Remove image
              </Choice>
            )}
          </div>
          <p className="mt-2 px-1 text-[11.5px] text-ink-3">The image you pick is saved on this phone, so it works offline.</p>
        </div>

        {/* Colour */}
        <div data-sec="color">
          <SectionTitle
            title="Pill background colour"
            sub="Fills the whole product pill"
            right={
              <button type="button" onClick={() => (up({ color: 'neutral' }), setHexStr(''))} className="flex h-9 items-center gap-1 rounded-full px-2 text-[12px] font-semibold text-primary">
                <RotateCcw size={14} /> Reset
              </button>
            }
          />
          <div className="grid grid-cols-9 gap-1.5">
            {COLOR_KEYS.map((k) => (
              <button
                key={k}
                type="button"
                aria-label={k}
                onClick={() => (up({ color: k }), setHexStr(''))}
                className={cx('press grid aspect-square place-items-center rounded-full border border-line', d.color === k && 'ring-[2.5px] ring-primary ring-offset-2 ring-offset-bg')}
                style={{ background: pillBg(k) }}
              >
                {d.color === k && <Check size={15} strokeWidth={3} />}
              </button>
            ))}
            <label className="press relative grid aspect-square cursor-pointer place-items-center overflow-hidden rounded-full" style={{ background: 'conic-gradient(#ff8a80,#ffd180,#ffff8d,#b9f6ca,#80d8ff,#b388ff,#ff80ab,#ff8a80)' }} aria-label="Custom colour picker">
              <Plus size={16} strokeWidth={3} className="text-ink" />
              <input
                type="color"
                className="absolute inset-0 opacity-0"
                value={d.color.startsWith('#') ? d.color : COLOR_HEX[d.color as keyof typeof COLOR_HEX] ?? '#ffffff'}
                onChange={(e) => {
                  const h = e.target.value.toUpperCase() as PillColor
                  setHexStr(h)
                  up({ color: h })
                }}
              />
            </label>
          </div>
          <div className="mt-3 grid grid-cols-[1fr_auto] items-start gap-2">
            <Field
              value={hexStr}
              onChange={(v) => {
                const h = (v.startsWith('#') ? v : `#${v}`).toUpperCase().slice(0, 7)
                setHexStr(h)
                if (isHexValid(h)) up({ color: h as PillColor })
              }}
              placeholder="#FFE4BF"
              prefix="HEX"
              error={hexStr.length > 1 && !isHexValid(hexStr) && hexStr.length >= 7 ? 'Use 6 digits like #FFE4BF' : ''}
            />
            <span className="grid h-[52px] w-[52px] place-items-center rounded-[18px] text-[17px] font-bold shadow-e1" style={{ background: pillBg(d.color), color: pillInk(d.color) }} title="Text contrast preview">
              Aa
            </span>
          </div>
          <p className="mt-1.5 px-1 text-[11.5px] text-ink-3">Text turns light or dark automatically to stay readable.</p>
        </div>

        {/* Special pricing */}
        <div data-sec="advanced" className="rounded-[26px] bg-surface p-4 shadow-e1">
          <div className="flex items-center gap-3">
            <span className="grid h-10 w-10 place-items-center rounded-full bg-lavender">
              <Sparkles size={18} />
            </span>
            <div className="flex-1">
              <p className="text-[15px] font-semibold">Special Pricing</p>
              <p className="text-[12px] leading-snug text-ink-3">Optional bundle offers such as 3 for ₹25</p>
            </div>
            <Toggle on={d.advanced} onChange={(v) => up({ advanced: v })} label="Special Pricing" />
          </div>
          {d.advanced && (
            <div className="anim-fade mt-4 space-y-5 border-t border-line/70 pt-4">
              <div data-sec="rules">
                <p className="mb-1 text-[13px] font-semibold text-ink-2">Special price rules</p>
                <p className="mb-2.5 text-[12px] leading-snug text-ink-3">
                  A rule applies only at that exact quantity. Example: 1 kg costs ₹160, 3 pieces cost ₹25, or 1 hour costs ₹300.
                </p>
                <div className="space-y-2">
                  {d.rules.map((r, i) => (
                    <div key={i} className="flex items-center gap-2">
                      <div className="flex h-12 flex-1 items-center rounded-full border border-line bg-bg px-4">
                        <input value={r.qty} inputMode="decimal" onChange={(e) => up({ rules: d.rules.map((x, j) => (j === i ? { ...x, qty: e.target.value } : x)) })} className="tnum w-full min-w-0 bg-transparent text-[15px] font-semibold outline-none" aria-label="Quantity" />
                        <span className="text-[13px] text-ink-3">{d.unit === 'custom' ? d.customUnit || 'unit' : d.unit === 'pc' ? 'pcs' : d.unit}</span>
                      </div>
                      <span className="text-ink-3">=</span>
                      <div className="flex h-12 flex-1 items-center rounded-full border border-line bg-bg px-4">
                        <span className="mr-1 text-[14px] text-ink-3">₹</span>
                        <input value={r.price} inputMode="decimal" onChange={(e) => up({ rules: d.rules.map((x, j) => (j === i ? { ...x, price: e.target.value } : x)) })} className="tnum w-full min-w-0 bg-transparent text-[15px] font-semibold outline-none" aria-label="Price" />
                      </div>
                      <IconBtn icon={X} label="Remove rule" size={40} onClick={() => up({ rules: d.rules.filter((_, j) => j !== i) })} />
                    </div>
                  ))}
                </div>
                <Btn variant="tonal" size="sm" icon={Plus} className="mt-2.5" onClick={() => up({ rules: [...d.rules, { qty: String(d.rules.length ? Number(d.rules[d.rules.length - 1].qty) * 2 || 1 : 1), price: '' }] })}>
                  Add Rule
                </Btn>
                {!d.rules.length && (
                  <p className="mt-2 px-1 text-[12px] text-ink-3">No rules yet. Normal price × quantity is used.</p>
                )}
              </div>

              {priceN > 0 && (
                <div className="rounded-[20px] bg-surface-2 p-3.5">
                  <p className="mb-2 text-[11px] font-bold tracking-wider text-ink-3 uppercase">Calculated price preview</p>
                  <div className="tnum space-y-1 text-[13px]">
                    {[1, 2, 5].map((qq) => {
                      const rules = d.rules.map((r) => ({ qty: Number(r.qty), price: Number(r.price) })).filter((r) => r.qty > 0 && r.price > 0)
                      const t = autoTotal(qq, priceN, rules)
                      const base = qq * priceN
                      return (
                        <div key={qq} className="flex justify-between">
                          <span className="text-ink-2">
                            {qq} {d.unit === 'pc' ? 'pcs' : d.unit === 'custom' ? d.customUnit || 'unit' : d.unit}
                          </span>
                          <span>
                            {t !== base && <span className="mr-2 text-ink-3 line-through">{inr(base)}</span>}
                            <b className={cx(t !== base && 'text-primary')}>{inr(t)}</b>
                          </span>
                        </div>
                      )
                    })}
                  </div>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <Field label="Purchase price" optional prefix="₹" value={d.cost} onChange={(v) => up({ cost: v })} inputMode="decimal" placeholder="0" />
                <Field label="MRP" optional prefix="₹" value={d.mrp} onChange={(v) => up({ mrp: v })} inputMode="decimal" placeholder="0" />
              </div>
              {Number(d.cost) > 0 && priceN > 0 && (
                <p className="tnum -mt-2 px-1 text-[12px] text-ink-3">
                  Margin {inr(priceN - Number(d.cost))} ({Math.round(((priceN - Number(d.cost)) / priceN) * 100)}%) · used for optional profit reports
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </Screen>
  )
}

/* ---------------- image sheets ---------------- */
function ImageMore({ p }: { p?: { name?: string; google?: boolean } }) {
  const { set } = useApp()
  const [tab, setTab] = useState<'all' | 'photo' | 'flat'>('all')
  const imgs = [
    { src: '/img/chicken.webp', style: 'photo' as const },
    { src: '/img/chicken-flat.webp', style: 'flat' as const },
    { src: '/img/fish.webp', style: 'photo' as const },
    { src: '/img/tomato.webp', style: 'photo' as const },
    { src: '/img/bread.webp', style: 'photo' as const },
    { src: '/img/chicken-flat.webp', style: 'flat' as const },
  ].filter((i) => tab === 'all' || i.style === tab)
  return (
    <Sheet title={`Images for “${p?.name || 'product'}”`} sub="From a free image provider">
      <div className="mb-3 flex gap-2">
        {(['all', 'photo', 'flat'] as const).map((t) => (
          <Choice key={t} active={tab === t} onClick={() => setTab(t)}>
            {t === 'all' ? 'All' : t === 'photo' ? 'Photos' : '2D art'}
          </Choice>
        ))}
      </div>
      <div className="grid grid-cols-3 gap-2">
        {imgs.map((im, i) => (
          <button key={i} type="button" onClick={() => patchDraft(set, { visual: { kind: 'image', ...im } })} className="press aspect-square overflow-hidden rounded-[20px] bg-surface shadow-e1">
            <img src={im.src} alt="" className="h-full w-full object-cover" />
          </button>
        ))}
      </div>
      <div className={cx('mt-4 rounded-[20px] p-3.5', p?.google ? 'bg-info-soft' : 'bg-surface-2')}>
        <p className="text-[13px] font-semibold">Can't find the right one?</p>
        <p className="mt-0.5 text-[12px] leading-snug text-ink-2">Search Google Images in your browser, then save the photo and pick it from your gallery, or copy its image link.</p>
        <Btn variant="outline" size="sm" icon={ExternalLink} className="mt-2.5">
          Open Google Images
        </Btn>
      </div>
    </Sheet>
  )
}

const MOCK_RESULTS = [
  { src: '/img/chicken.webp', source: 'ExampleStock', licence: 'CC0 · mock result', label: 'Fresh chicken' },
  { src: '/img/chicken-flat.webp', source: 'OpenDoodle', licence: 'CC0 · mock result', label: 'Chicken 2D' },
  { src: '/img/fish.webp', source: 'ExampleStock', licence: 'CC0 · mock result', label: 'Fish on ice' },
  { src: '/img/tomato.webp', source: 'ExampleStock', licence: 'CC0 · mock result', label: 'Tomatoes' },
  { src: '/img/bread.webp', source: 'Mock Food Library', licence: 'CC0 · mock result', label: 'Bread loaf' },
]

function ImageSearch({ p }: { p?: { name?: string } }) {
  const { s, set, interactive } = useApp()
  const online = s.online
  const [q, setQ] = useState(p?.name ?? '')
  const [state, setState] = useState<'idle' | 'loading' | 'ok' | 'empty' | 'error'>('idle')
  const [sel, setSel] = useState<number | null>(null)
  const run = (term: string) => {
    setSel(null)
    if (!online) return setState('error')
    setState('loading')
    window.setTimeout(() => {
      if (!term.trim() || /zz/i.test(term)) return setState('empty')
      setState('ok')
    }, 850)
  }
  return (
    <Sheet
      title="Search product images"
      sub="Prototype results · production needs a licensed image provider"
      tall
      footer={
        sel === null ? (
          <Btn size="lg" full disabled={state !== 'ok'} onClick={() => setSel(0)}>
            {state === 'ok' ? 'Choose an image' : 'Search first'}
          </Btn>
        ) : (
          <div className="flex gap-2">
            <Btn size="lg" variant="outline" onClick={() => setSel(null)}>
              Cancel
            </Btn>
            <Btn
              size="lg"
              className="flex-1"
              icon={Check}
              onClick={() => {
                const im = MOCK_RESULTS[sel]
                patchDraft(set, { visual: { kind: 'image', src: im.src, style: im.src.includes('flat') ? 'flat' : 'photo' } })
              }}
            >
              Select Image
            </Btn>
          </div>
        )
      }
    >
      <div className="mb-3 flex gap-2">
        <div className="min-w-0 flex-1">
          <SearchField value={q} onChange={setQ} onFocus={() => state === 'idle' && run(q)} placeholder="Try chicken, fish, tomato" autoFocus={interactive} />
        </div>
        <Btn icon={Search} onClick={() => run(q)}>
          Search
        </Btn>
      </div>
      <p className="mb-3 rounded-[14px] bg-warn-soft px-3 py-2 text-[11.5px] leading-snug text-warn">
        These are representative mock results inside the design prototype. They do not come from a working external image API. The production Android app will use a legitimate image provider with licence information.
      </p>

      {state === 'idle' && (
        <div className="py-10 text-center text-[13px] text-ink-3">Search to see image results.</div>
      )}
      {state === 'loading' && (
        <div className="grid grid-cols-2 gap-2">
          {[0, 1, 2, 3].map((i) => (
            <div key={i} className="skeleton aspect-square rounded-[20px]" />
          ))}
        </div>
      )}
      {state === 'error' && (
        <div className="space-y-3 rounded-[22px] bg-surface p-5 text-center shadow-e1">
          <WifiOff size={26} className="mx-auto text-ink-3" />
          <p className="text-[15px] font-semibold">Network unavailable</p>
          <p className="text-[12.5px] text-ink-3">Image search needs internet. Emoji, gallery and camera images still work offline.</p>
          <Btn size="sm" variant="tonal" icon={RefreshCw} onClick={() => run(q)}>
            Retry
          </Btn>
        </div>
      )}
      {state === 'empty' && (
        <div className="space-y-2 py-8 text-center">
          <ImageOff size={28} className="mx-auto text-ink-3" />
          <p className="text-[15px] font-semibold">No images found</p>
          <p className="text-[12.5px] text-ink-3">Try a shorter word, or use an emoji or your gallery.</p>
        </div>
      )}
      {state === 'ok' && sel === null && (
        <div className="grid grid-cols-2 gap-2">
          {MOCK_RESULTS.map((im, i) => (
            <button
              key={i}
              type="button"
              onClick={() => setSel(i)}
              className="press overflow-hidden rounded-[20px] bg-surface text-left shadow-e1"
            >
              <img src={im.src} alt={im.label} className="aspect-[4/3] w-full object-cover" />
              <span className="block px-2.5 py-2">
                <span className="block truncate text-[12.5px] font-semibold">{im.label}</span>
                <span className="block truncate text-[10.5px] text-ink-3">{im.source} · {im.licence}</span>
              </span>
            </button>
          ))}
        </div>
      )}
      {state === 'ok' && sel !== null && (
        <div className="anim-pop space-y-3">
          <img src={MOCK_RESULTS[sel].src} alt={MOCK_RESULTS[sel].label} className="w-full rounded-[24px] object-cover" />
          <div className="rounded-[20px] bg-surface p-3 shadow-e1">
            <p className="text-[14px] font-semibold">{MOCK_RESULTS[sel].label}</p>
            <p className="text-[12px] text-ink-3">Source: {MOCK_RESULTS[sel].source}</p>
            <p className="mt-1 text-[11.5px] text-ink-3">{MOCK_RESULTS[sel].licence}. Mock preview only.</p>
          </div>
        </div>
      )}
    </Sheet>
  )
}

function ImageUrl() {
  const { set, interactive } = useApp()
  const [url, setUrl] = useState('https://images.example.com/tomato.jpg')
  const [state, setState] = useState<'idle' | 'loading' | 'ok' | 'bad'>('idle')
  return (
    <Sheet
      title="Import image URL"
      footer={
        state === 'ok' ? (
          <Btn size="lg" full icon={Check} onClick={() => patchDraft(set, { visual: { kind: 'image', src: '/img/tomato.webp', style: 'photo' } })}>
            Use this image
          </Btn>
        ) : (
          <Btn
            size="lg"
            full
            onClick={() => {
              setState('loading')
              window.setTimeout(() => setState(/^https?:\/\/.+\.(jpe?g|png|webp)$/i.test(url) ? 'ok' : 'bad'), 700)
            }}
          >
            {state === 'loading' ? 'Fetching…' : 'Fetch image'}
          </Btn>
        )
      }
    >
      <Field label="Image link" value={url} onChange={(v) => (setUrl(v), setState('idle'))} icon={Link} autoFocus={interactive} error={state === 'bad' && 'That link is not an image. Use a link ending in .jpg, .png or .webp.'} />
      {state === 'loading' && <div className="skeleton mt-4 h-40 rounded-[24px]" />}
      {state === 'ok' && <img src="/img/tomato.webp" alt="Imported preview" className="anim-pop mt-4 h-40 w-full rounded-[24px] object-cover" />}
      <p className="mt-3 text-[12px] text-ink-3">An optimized copy is stored on this phone.</p>
    </Sheet>
  )
}

function Gallery() {
  const { nav } = useApp()
  const tiles = ['/img/tomato.webp', '/img/chicken.webp', '/img/bread.webp', '/img/fish.webp', '/img/chicken-flat.webp', '/img/shop.webp']
  return (
    <Screen header={<TopBar title="Choose a photo" sub="Android photo picker" onBack={nav.pop} />}>
      <div className="px-4 pt-4">
        <div className="mb-3 flex gap-2">
          <Choice active>Photos</Choice>
          <Choice>Albums</Choice>
        </div>
        <p className="mb-2 px-1 text-[12px] font-bold text-ink-3">Today</p>
        <div className="grid grid-cols-3 gap-1">
          {[...tiles, ...tiles.slice(0, 3)].map((t, i) => (
            <button key={i} type="button" onClick={() => nav.push('crop', { src: t })} className="press aspect-square overflow-hidden rounded-[10px] first:rounded-tl-[22px] [&:nth-child(3)]:rounded-tr-[22px]">
              <img src={t} alt="" className="h-full w-full object-cover" />
            </button>
          ))}
        </div>
        <p className="mt-4 text-center text-[12px] text-ink-3">Only the photo you pick is shared with the app.</p>
      </div>
    </Screen>
  )
}

function Crop({ p }: { p?: { src?: string } }) {
  const { set } = useApp()
  const src = p?.src ?? '/img/tomato.webp'
  const [zoom, setZoom] = useState(1.15)
  const [rot, setRot] = useState(0)
  return (
    <div className="theme-dark absolute inset-0 flex flex-col bg-[#0d0f0d] text-[#e6eae3]">
      <div className="flex items-center gap-2 px-3 pt-[46px]">
        <IconBtn icon={X} label="Cancel" onClick={() => set((x) => ({ ...x, stack: x.stack.slice(0, -1) }))} size={44} />
        <span className="flex-1 text-[16px] font-bold">Crop & preview</span>
        <IconBtn icon={RotateCw} label="Rotate" onClick={() => setRot((r) => r + 90)} size={44} />
      </div>
      <div className="relative mx-4 mt-4 aspect-square overflow-hidden rounded-[28px] bg-black">
        <img src={src} alt="" className="h-full w-full object-cover transition-transform" style={{ transform: `scale(${zoom}) rotate(${rot}deg)` }} />
        <div className="pointer-events-none absolute inset-0" style={{ background: 'radial-gradient(circle at center, transparent 42%, rgba(0,0,0,0.6) 42.3%)' }} />
        <div className="pointer-events-none absolute inset-[8%] rounded-full border-2 border-white/80" />
      </div>
      <div className="mx-6 mt-5 flex items-center gap-3">
        <ZoomIn size={18} className="text-[#879085]" />
        <input type="range" min={1} max={2.5} step={0.01} value={zoom} onChange={(e) => setZoom(Number(e.target.value))} className="flex-1 accent-[#8BD5B0]" aria-label="Zoom" />
      </div>
      <div className="mx-4 mt-5 rounded-[24px] bg-[#1a1e1a] p-3">
        <p className="mb-2 text-[11px] font-bold tracking-wider text-[#879085] uppercase">Pill preview</p>
        <div className="flex gap-2">
          {(['coral', 'neutral'] as const).map((c) => (
            <div key={c} className="flex h-[60px] flex-1 items-center gap-2.5 rounded-full py-2 pr-4 pl-2" style={{ background: c === 'coral' ? '#FFDAD6' : '#fff', color: '#202420' }}>
              <span className="h-11 w-11 shrink-0 overflow-hidden rounded-full">
                <img src={src} alt="" className="h-full w-full object-cover" style={{ transform: `scale(${zoom}) rotate(${rot}deg)` }} />
              </span>
              <span className="text-[13px] leading-tight font-semibold">
                Tomato
                <span className="block font-medium opacity-70">₹40/kg</span>
              </span>
            </div>
          ))}
        </div>
      </div>
      <div className="mt-auto px-4 pb-9">
        <p className="mb-3 text-center text-[12px] text-[#879085]">Saved as a 256 px copy on this phone (≈18 KB)</p>
        <Btn size="lg" full icon={Check} onClick={() => patchDraft(set, { visual: { kind: 'image', src, style: 'photo' } }, 2)}>
          Use photo
        </Btn>
      </div>
    </div>
  )
}

function ItemMenu({ p }: { p: { id: string } }) {
  const { s, set, nav } = useApp()
  const pr = s.products.find((x) => x.id === p.id)
  if (!pr) return null
  const close = () => nav.closeSheet()
  const duplicate = () => {
    const id = `p-${Date.now().toString(36)}`
    set((x) => ({ ...x, products: [{ ...pr, id, name: `${pr.name} (copy)`, barcodes: undefined, archived: false }, ...x.products], sheet: null }))
    nav.toast(`${pr.name} duplicated`)
  }
  const toggleArchive = () => {
    set((x) => ({ ...x, products: x.products.map((k) => (k.id === pr.id ? { ...k, archived: !k.archived } : k)), sheet: null }))
    nav.toast(pr.archived ? `${pr.name} restored to the catalogue` : `${pr.name} archived · old bills are unchanged`)
  }
  return (
    <Sheet title={pr.name} sub={`${inr(pr.price)}${unitSuffix(pr.unit, pr.customUnit)} · ${pr.archived ? 'Archived' : 'Active'}`} footer={<Btn variant="outline" size="lg" full onClick={close}>Cancel</Btn>}>
      <div className="overflow-hidden rounded-[22px] bg-surface shadow-e1">
        {[
          { icon: Pencil, label: 'Edit Item', sub: 'Name, price, unit, image', on: () => nav.push('editor', { id: pr.id }) },
          { icon: Copy, label: 'Duplicate Item', sub: 'Copy every setting except barcodes', on: duplicate },
          { icon: ScanBarcode, label: 'Barcode management', sub: `${pr.barcodes?.length ?? 0} barcode(s)`, on: () => nav.push('editor', { id: pr.id, focus: 'barcode' }) },
          { icon: Archive, label: pr.archived ? 'Unarchive Item' : 'Archive Item', sub: pr.archived ? 'Show it in the billing catalogue again' : 'Hide it without deleting past bills', on: toggleArchive },
          { icon: Trash2, label: 'Delete Item', sub: 'Permanent · past bills keep their copy', on: () => { nav.closeSheet(); nav.dialog('productDelete', { id: pr.id }) } },
        ].map(({ icon: I, label, sub, on }) => (
          <button key={label} type="button" onClick={on} className="flex min-h-[62px] w-full items-center gap-3 px-4 py-2.5 text-left [&+&]:border-t [&+&]:border-line/60">
            <span className="grid h-10 w-10 shrink-0 place-items-center rounded-full bg-surface-2"><I size={18} /></span>
            <span className="min-w-0 flex-1"><span className="block text-[14.5px] font-medium">{label}</span><span className="block text-[11.5px] text-ink-3">{sub}</span></span>
          </button>
        ))}
      </div>
    </Sheet>
  )
}

function ProductDelete({ p }: { p: { id: string; fromEditor?: boolean } }) {
  const { s, set, nav } = useApp()
  const pr = s.products.find((x) => x.id === p.id) ?? s.products[0]
  if (!pr) return null
  return (
    <Dialog
      icon={Trash2}
      tone="danger"
      title={`Delete ${pr.name}?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Cancel
          </Btn>
          <Btn
            variant="danger"
            onClick={() => {
              set((x) => ({ ...x, products: x.products.filter((k) => k.id !== pr.id), dialog: null, stack: p.fromEditor ? x.stack.slice(0, -1) : x.stack }))
              nav.toast(`${pr.name} deleted`)
            }}
          >
            Delete product
          </Btn>
        </>
      }
    >
      It will be removed from Items and every category. Past bills keep the original name and price.
    </Dialog>
  )
}

export const tabs = { items: ItemsTab }
export const screens = { editor: Editor, gallery: Gallery, crop: Crop }
export const sheets = { imageMore: ImageMore, imageUrl: ImageUrl, imageSearch: ImageSearch, itemMenu: ItemMenu }
function DupBarcode({ p }: { p: { code: string; other: string } }) {
  const { set, nav } = useApp()
  return (
    <Dialog
      icon={TriangleAlert}
      tone="warn"
      title="Barcode already in use"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Edit barcode
          </Btn>
          <Btn variant="tonal" onClick={() => updateDraft(set, (d) => ({ moves: [...d.moves, p.code] }))}>
            Move to this item
          </Btn>
        </>
      }
    >
      <span className="tnum mx-auto mb-2 block w-fit rounded-full bg-surface-2 px-3 py-1 font-mono text-[14px] font-semibold tracking-wider text-ink">{p.code}</span>
      This barcode belongs to <b className="text-ink">{p.other}</b>. Each barcode can open only one item, so choose where it should go before saving.
    </Dialog>
  )
}

export const dialogs = { productDelete: ProductDelete, dupBarcode: DupBarcode }
