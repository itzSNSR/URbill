import { useMemo, useState } from 'react'
import {
  ArrowRight,
  Check,
  CloudUpload,
  FolderMinus,
  GripVertical,
  Info,
  Lock,
  MoreVertical,
  ScanBarcode,
  Settings,
  Package,
  Palette,
  Pencil,
  Plus,
  Search,
  Sparkles,
  Star,
  Store as StoreIcon,
  Tag,
  Trash2,
  TriangleAlert,
} from 'lucide-react'
import {
  SAMPLE_CATEGORIES,
  SAMPLE_PRODUCTS,
  autoTotal,
  cartSubtotal,
  fmtQty,
  inr,
  isWeighted,
  ruleHit,
  unitSuffix,
  type Product,
} from '../data'
import { useApp } from '../state'
import { unreadAnnouncements } from '../announcements'
import {
  Btn,
  CatPill,
  Checkbox,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  ProductPill,
  ProductVisual,
  Row,
  SearchField,
  Sheet,
  StoreLogo,
  Toggle,
  TopBar,
  LayoutSwitch,
  ProductTile,
  cx,
  pillBg,
  pillInk,
  STATUS_H,
  SCANNER_LIFT,
} from '../ui'

export function useCartBadge() {
  const { s } = useApp()
  return (id: string) => {
    const lines = s.cart.filter((l) => l.productId === id)
    if (!lines.length) return undefined
    const q = lines.reduce((a, l) => a + l.qty, 0)
    return fmtQty(q, lines[0].unit, lines[0].customUnit)
  }
}

function BillBar() {
  const { s, nav } = useApp()
  if (!s.cart.length) return null
  const total = cartSubtotal(s.cart)
  return (
    <button
      type="button"
      onClick={() => nav.push('cart')}
      style={{ bottom: 96 + (s.barcode.enabled ? SCANNER_LIFT : 0) }}
      className="press absolute inset-x-4 z-30 flex h-14 items-center gap-3 rounded-full bg-primary pr-2 pl-2 text-on-primary shadow-e3"
    >
      <span key={s.cart.length} className="anim-bump tnum grid h-10 min-w-10 place-items-center rounded-full bg-on-primary/15 px-2 text-[15px] font-bold">
        {s.cart.length}
      </span>
      <span className="flex-1 text-left leading-tight">
        <span className="block text-[11px] font-medium opacity-80">{s.cart.length === 1 ? '1 item' : `${s.cart.length} items`} · Current bill</span>
        <span key={total} className="anim-fade tnum block text-[17px] font-bold">
          {inr(total)}
        </span>
      </span>
      <span className="flex h-10 items-center gap-1.5 rounded-full bg-on-primary px-3.5 text-[13.5px] font-semibold text-primary">
        View Bill <ArrowRight size={16} strokeWidth={2.5} />
      </span>
    </button>
  )
}

function BillingTab() {
  const { s, set, nav, act } = useApp()
  const cat = s.categories.find((c) => c.id === s.activeCat) ?? s.categories[0]
  const q = s.search.trim().toLowerCase()
  const activeProducts = useMemo(() => s.products.filter((p) => !p.archived), [s.products])
  const list = useMemo(() => {
    if (q) return activeProducts.filter((p) => p.name.toLowerCase().includes(q))
    return cat.id === 'all' ? activeProducts : activeProducts.filter((p) => p.cats.includes(cat.id))
  }, [activeProducts, cat.id, q])
  const nextNo = `${s.billPrefix}${Math.max(1048, ...s.bills.map((b) => Number(b.no.replace(/\D/g, '')) || 0)) + 1}`
  const linesOf = (id: string) => s.cart.filter((l) => l.productId === id)
  const qtyOf = (id: string) => linesOf(id).reduce((a, l) => a + l.qty, 0)
  const openQty = (p: Product) => {
    const line = linesOf(p.id)[0]
    nav.sheet('qty', { productId: p.id, lineId: line?.id, fromCat: cat.id !== 'all' ? cat.id : undefined })
  }
  const tap = (p: Product) => {
    if (isWeighted(p.unit)) return openQty(p)
    const line = linesOf(p.id)[0]
    if (line) return openQty(p)
    navigator.vibrate?.(10)
    act.addToCart(p)
  }
  const stepFor = (p: Product) => (p.unit === 'kg' || p.unit === 'L' ? 0.25 : 1)
  const plus = (p: Product) => {
    const line = linesOf(p.id)[0]
    if (!line) {
      if (isWeighted(p.unit)) return openQty(p)
      navigator.vibrate?.(10)
      return act.addToCart(p)
    }
    navigator.vibrate?.(8)
    act.updateLine(line.id, { qty: Math.round((line.qty + stepFor(p)) * 1000) / 1000 })
  }
  const minus = (p: Product) => {
    const line = linesOf(p.id)[0]
    if (!line) return
    act.stepLine(line.id, -stepFor(p))
  }
  const searching = s.searchOpen || !!q
  const cols = s.layout === 'list' ? 'grid-cols-1' : 'grid-cols-2 gap-2.5'

  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="relative z-10 shrink-0 space-y-2.5 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar
          lead={
            <span className="pl-0.5">
              <StoreLogo v={s.store.logo} size={42} />
            </span>
          }
          title={s.store.name}
          sub={`New bill · ${nextNo}`}
          actions={
            <span className="flex items-center">
              <span className="relative">
                <IconBtn icon={Settings} label="Settings" onClick={() => nav.openSettings()} size={44} />
                {unreadAnnouncements(s.announcementsRead, s.announcementsCleared).length > 0 && (
                  <span className="pointer-events-none absolute top-2 right-2 h-2.5 w-2.5 rounded-full bg-danger ring-2 ring-surface" />
                )}
              </span>
              <IconBtn icon={MoreVertical} label="More options" onClick={() => nav.sheet('overflow')} size={44} />
            </span>
          }
        />
        <div className="flex items-center gap-2 px-3">
          <div className="min-w-0 flex-1">
            <SearchField
              value={s.search}
              onFocus={() => set((x) => ({ ...x, searchOpen: true }))}
              onChange={(v) => set((x) => ({ ...x, search: v, searchOpen: true }))}
              placeholder={`Search ${s.products.length} products`}
            />
          </div>
          <LayoutSwitch
            value={s.layout}
            onChange={(v) => {
              set((x) => ({ ...x, layout: v }))
              navigator.vibrate?.(6)
            }}
          />
        </div>
        {searching && (
          <div className="flex justify-end px-3">
            <button type="button" onClick={nav.back} className="text-[13px] font-semibold text-primary">
              Cancel search
            </button>
          </div>
        )}
        {!searching && (
          <>
            <div className="no-scrollbar flex gap-2 overflow-x-auto px-3 py-0.5">
              {s.categories.map((c) => (
                <CatPill
                  key={c.id}
                  label={c.name}
                  active={c.id === cat.id}
                  isDefault={c.id === s.defaultCat && s.defaultCat !== 'all'}
                  onTap={() => set((x) => ({ ...x, activeCat: c.id }))}
                  onLong={() => nav.sheet('catMenu', { catId: c.id })}
                />
              ))}
              <CatPill icon={Plus} dashed onTap={() => nav.sheet('catCreate')} />
            </div>
            <div className="flex items-center justify-between px-4">
              <span className="flex items-center gap-1.5 text-[11.5px] text-ink-3">
                {list.length} items
                {s.sampleMode && <span className="rounded-full bg-warn-soft px-1.5 py-0.5 text-[9.5px] font-semibold tracking-wide text-warn uppercase">Demo catalogue</span>}
              </span>
              <button
                type="button"
                onClick={() => nav.sheet('catMenu', { catId: cat.id })}
                className="text-[12px] font-semibold text-primary"
              >
                Manage categories
              </button>
            </div>
          </>
        )}
      </div>

      <div className="no-scrollbar @container min-h-0 flex-1 overflow-y-auto px-3 pt-1.5" style={{ paddingBottom: (s.cart.length ? 172 : 112) + (s.barcode.enabled ? SCANNER_LIFT : 0) }}>
        {searching && !q && (
          <div className="anim-fade space-y-4 pt-1">
            <div>
              <p className="mb-2 px-1 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">Recent</p>
              <div className="flex flex-wrap gap-2">
                {['chicken', 'milk', 'tomato', 'egg'].map((r) => (
                  <Choice key={r} onClick={() => set((x) => ({ ...x, search: r }))}>
                    <Search size={14} /> {r}
                  </Choice>
                ))}
              </div>
            </div>
            <p className="px-1 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">Frequently billed</p>
          </div>
        )}
        {q && (
          <p className="px-1 pt-1 pb-2.5 text-[13px] text-ink-3">
            {list.length} result{list.length === 1 ? '' : 's'} for <b className="text-ink">“{s.search}”</b>
          </p>
        )}

        {s.products.filter((p) => !p.archived).length === 0 ? (
          <EmptyState
            icon={Package}
            tone={0}
            title="Add your first product"
            body="Products you add in Items appear here in All, ready to tap and bill."
            action={
              <div className="flex flex-col items-center gap-2">
                <Btn icon={Plus} onClick={() => (nav.tab('items'), nav.push('editor'))}>
                  Add item
                </Btn>
                <Btn
                  variant="text"
                  icon={Sparkles}
                  onClick={() => set((x) => ({ ...x, products: SAMPLE_PRODUCTS, categories: SAMPLE_CATEGORIES }))}
                >
                  Load sample shop items
                </Btn>
              </div>
            }
          />
        ) : q && !list.length ? (
          <EmptyState
            icon={Search}
            tone={3}
            compact
            title="No matching products"
            body={`Nothing called “${s.search}” yet.`}
            action={
              <Btn variant="tonal" icon={Plus} onClick={() => nav.push('editor', { name: s.search })}>
                Add “{s.search}” as item
              </Btn>
            }
          />
        ) : !q && !searching && cat.id !== 'all' && !list.length ? (
          <EmptyState
            icon={Tag}
            tone={1}
            compact
            title={`${cat.name} is empty`}
            body="Add products you already created. They stay in All too."
            action={
              <Btn icon={Plus} onClick={() => nav.sheet('catAddProducts', { catId: cat.id })}>
                Add existing items
              </Btn>
            }
          />
        ) : (
          <div className={cx('grid @[560px]:grid-cols-3', cols)}>
            {(searching && !q ? s.products.slice(0, 8) : list).map((p) => (
              <ProductTile
                key={p.id}
                p={p}
                layout={s.layout}
                qty={qtyOf(p.id)}
                onTap={() => openQty(p)}
                onPlus={() => plus(p)}
                onMinus={() => minus(p)}
                onLong={() => openQty(p)}
              />
            ))}
            {!searching && cat.id !== 'all' && (
              <button
                type="button"
                onClick={() => nav.sheet('catAddProducts', { catId: cat.id })}
                className={cx(
                  'press flex items-center justify-center gap-2 rounded-[24px] border-2 border-dashed border-ink-3/60 text-[14px] font-semibold text-ink-2',
                  s.layout === 'list' ? 'min-h-[68px]' : 'min-h-[164px]',
                )}
              >
                <Plus size={18} strokeWidth={2.4} /> Add Existing Item
              </button>
            )}
          </div>
        )}
      </div>
      <BillBar />
    </div>
  )
}

/* ------------------------------------------------------------------ */
/* Quick quantity & custom price sheet                                 */
/* ------------------------------------------------------------------ */

const QUICK_KG = [0.25, 0.5, 1, 1.5, 2, 3]
const QUICK_PC = [1, 2, 3, 5, 6, 12]

export function QtySheet({
  p,
}: {
  p: { productId: string; lineId?: string; qty?: string; custom?: boolean; customPrice?: string; rate?: string; editRate?: boolean; fromCat?: string; save?: boolean; fromScan?: string }
}) {
  const { s, set, nav, act, interactive } = useApp()
  const product = s.products.find((x) => x.id === p.productId) ?? SAMPLE_PRODUCTS[0]
  const line = p.lineId ? s.cart.find((l) => l.id === p.lineId) : undefined
  const weighted = isWeighted(product.unit)
  const massUnit = product.unit === 'kg' || product.unit === 'L'
  const [qtyStr, setQtyStr] = useState(p.qty ?? (line ? String(line.qty) : weighted ? '1' : '1'))
  const [sub, setSub] = useState<'base' | 'small'>('base')
  const [custom, setCustom] = useState(p.custom ?? (line ? line.custom !== null : false))
  const [customStr, setCustomStr] = useState(p.customPrice ?? (line?.custom != null ? String(line.custom) : ''))
  const [editRate, setEditRate] = useState(!!p.editRate)
  const [rateStr, setRateStr] = useState(p.rate ?? String(line?.rate ?? product.price))
  const [saveDefault, setSaveDefault] = useState(!!p.save)
  const [showInfo, setShowInfo] = useState(false)
  const [askQty, setAskQty] = useState(false)

  const shown = Number(qtyStr)
  const qty = sub === 'small' ? shown / 1000 : shown
  const rate = Number(rateStr)
  const qtyErr = !qtyStr || !(qty > 0) ? 'Enter a quantity above 0' : !weighted && !Number.isInteger(qty) ? 'Use whole numbers for this item' : ''
  const rateErr = !(rate > 0) ? 'Enter a valid rate' : ''
  const auto = qtyErr || rateErr ? 0 : autoTotal(qty, rate, rate === product.price ? product.rules : undefined)
  const hit = rate === product.price ? ruleHit(qty, product.rules) : undefined
  const customVal = Number(customStr)
  const customErr = custom && (!customStr || !(customVal > 0)) ? 'Enter the final price the customer pays' : ''
  const final = custom && !customErr ? customVal : auto
  const invalid = !!(qtyErr || rateErr || customErr)
  const rateChanged = rate !== product.price && !rateErr
  const smallU = product.unit === 'L' ? 'ml' : 'g'
  const baseU = product.unit === 'custom' ? product.customUnit ?? 'unit' : product.unit === 'pc' || product.unit === 'open' ? 'pcs' : product.unit

  const setQ = (n: number) => {
    const v = Math.max(0, Math.round(n * 1000) / 1000)
    setQtyStr(String(sub === 'small' ? Math.round(v * 1000) : v))
  }
  const step = weighted ? (sub === 'small' ? 0.05 : massUnit ? 0.25 : 1) : 1

  const submit = (asked = false) => {
    if (invalid) return
    if (!asked && line && line.custom !== null && (qty !== line.qty || rate !== line.rate)) return setAskQty(true)
    const c = custom ? customVal : null
    if (line) act.updateLine(line.id, { qty, custom: c, rate })
    else act.addToCart(product, qty, c, rate)
    if (saveDefault && rateChanged) {
      act.saveProduct({ ...product, price: rate })
      nav.toast(`Default rate saved: ${inr(rate)}${unitSuffix(product.unit)}`)
    }
    navigator.vibrate?.(14)
    if (p.fromScan) {
      // Scanned weighted item: record the scan, then stay in the scanner (continuous) or return to billing.
      set((x) => ({
        ...x,
        sheet: null,
        lastScan: { productId: product.id, code: p.fromScan!, added: qty, inCart: qty, at: Date.now() },
        stack: x.barcode.continuous ? x.stack : x.stack.filter((o) => o.type !== 'scanner'),
      }))
      if (!s.barcode.continuous) nav.toast(`${product.name} added — ${inr(final, true)}`)
      return
    }
    nav.closeSheet()
  }

  return (
    <Sheet
      lead={
        <span className="grid h-14 w-14 place-items-center rounded-full" style={{ background: pillBg(product.color), color: pillInk(product.color) }}>
          <ProductVisual v={product.visual} size={product.visual.kind === 'image' ? 56 : 44} ring={false} name={product.name} />
        </span>
      }
      title={product.name}
      sub={
        <span className="tnum">
          Default rate {inr(product.price)}
          {unitSuffix(product.unit, product.customUnit)}
          {product.rules?.length ? ' · Offers available' : ''}
        </span>
      }
      footer={
        <div className="flex gap-2">
          {line && <IconBtn icon={Trash2} label="Remove from bill" tone="danger" size={56} onClick={() => (act.removeLine(line.id), nav.closeSheet())} />}
          <Btn size="lg" full disabled={invalid} onClick={submit} className="flex-1">
            {line ? 'Update item' : 'Add to Bill'} · <span className="tnum">{inr(final)}</span>
          </Btn>
        </div>
      }
    >
      <div className="space-y-4">
        {/* Rate */}
        <div className="rounded-[20px] bg-surface p-3 shadow-e1">
          {!editRate ? (
            <div className="flex items-center gap-2">
              <span className="flex-1 pl-1 text-[14px] text-ink-2">
                Selling rate{' '}
                <b className="tnum text-ink">
                  {inr(rate)}
                  {unitSuffix(product.unit, product.customUnit) || ' each'}
                </b>
              </span>
              <Btn variant="tonal" size="sm" icon={Pencil} onClick={() => setEditRate(true)}>
                Edit rate
              </Btn>
            </div>
          ) : (
            <div className="space-y-1">
              <Field
                label={`Rate for this sale${unitSuffix(product.unit, product.customUnit) ? ` (per ${baseU})` : ''}`}
                prefix="₹"
                value={rateStr}
                onChange={setRateStr}
                inputMode="decimal"
                error={rateErr}
                autoFocus={interactive && !p.editRate}
              />
              {rateChanged && (
                <div className="anim-fade">
                  <Checkbox on={saveDefault} onChange={setSaveDefault} label={<>Save {inr(rate)}{unitSuffix(product.unit)} as default rate</>} />
                  <p className="-mt-1.5 pl-[34px] text-[12px] text-ink-3">Leave unticked to change the price for this sale only.</p>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Quantity */}
        <div>
          <div className="mb-2 flex items-center justify-between px-1">
            <span className="text-[13px] font-semibold text-ink-2">Quantity</span>
            {massUnit && (
              <div className="flex rounded-full bg-surface-2 p-0.5 text-[12px] font-bold">
                {(['base', 'small'] as const).map((u) => (
                  <button
                    key={u}
                    type="button"
                    onClick={() => {
                      if (u === sub) return
                      setSub(u)
                      setQtyStr(String(u === 'small' ? Math.round(qty * 1000) : Math.round(qty * 1000) / 1000 / 1))
                    }}
                    className={cx('h-8 rounded-full px-3', sub === u ? 'bg-surface text-ink shadow-e1' : 'text-ink-3')}
                  >
                    {u === 'base' ? product.unit : smallU}
                  </button>
                ))}
              </div>
            )}
          </div>
          <div className="flex items-center gap-2">
            <button type="button" aria-label="Decrease" onClick={() => setQ(qty - step)} className="press grid h-14 w-14 shrink-0 place-items-center rounded-full bg-surface text-[22px] font-bold shadow-e1">
              −
            </button>
            <div className={cx('flex h-14 flex-1 items-center rounded-full border bg-surface px-5', qtyErr ? 'border-danger ring-1 ring-danger' : 'border-line focus-within:border-primary')}>
              <input
                value={qtyStr}
                inputMode="decimal"
                onChange={(e) => setQtyStr(e.target.value.replace(/[^0-9.]/g, ''))}
                className="tnum w-full min-w-0 bg-transparent text-center text-[24px] font-bold outline-none"
                aria-label="Quantity"
              />
              <span className="text-[15px] font-semibold text-ink-3">{sub === 'small' ? smallU : baseU}</span>
            </div>
            <button type="button" aria-label="Increase" onClick={() => setQ(qty + step)} className="press grid h-14 w-14 shrink-0 place-items-center rounded-full bg-primary text-[22px] font-bold text-on-primary shadow-e1">
              +
            </button>
          </div>
          {qtyErr && <p className="mt-1.5 px-1 text-[12px] font-medium text-danger">{qtyErr}</p>}
          <div className="no-scrollbar -mx-5 mt-3 flex gap-2 overflow-x-auto px-5">
            {(massUnit ? QUICK_KG : QUICK_PC).map((v) => (
              <Choice key={v} active={Math.abs(qty - v) < 0.0001} onClick={() => setQtyStr(String(sub === 'small' ? v * 1000 : v))}>
                {massUnit ? (v < 1 ? `${v * 1000}${smallU}` : `${v}${product.unit}`) : `${v}`}
              </Choice>
            ))}
          </div>
        </div>

        {/* Custom price toggle directly below quantity */}
        <div className={cx('rounded-[22px] p-4 transition-colors', custom ? 'bg-primary-soft' : 'bg-surface shadow-e1')}>
          <div className="flex items-center gap-3">
            <span className={cx('grid h-10 w-10 place-items-center rounded-full', custom ? 'bg-primary text-on-primary' : 'bg-surface-2')}>
              <Tag size={18} />
            </span>
            <div className="flex-1">
              <p className="flex items-center gap-1 text-[15px] font-semibold">
                Custom Price
                <button
                  type="button"
                  aria-label="How custom price works"
                  onClick={() => setShowInfo((v) => !v)}
                  className="grid h-6 w-6 place-items-center rounded-full text-ink-3"
                >
                  <Info size={14} />
                </button>
              </p>
              <p className={cx('text-[12px] leading-snug', custom ? 'text-on-primary-soft/80' : 'text-ink-3')}>
                {custom ? 'Customer pays the price you enter' : 'Set a negotiated final price'}
              </p>
            </div>
            <Toggle on={custom} onChange={setCustom} label="Custom Price" />
          </div>
          {showInfo && (
            <div className="anim-fade mt-3 rounded-[16px] bg-surface/80 p-3 text-[12.5px] leading-snug text-ink-2">
              <b className="text-ink">Example</b>
              <p className="mt-1">Chicken normally costs ₹160/kg. Two kilograms normally cost ₹320. The shopkeeper can override the current line total to ₹240.</p>
              <p className="mt-1.5">This affects only the current bill, not the permanent product price. When custom price is off, the calculated price returns.</p>
            </div>
          )}
          {custom && (
            <div className="anim-fade mt-3">
              <Field
                label="Final selling price"
                prefix="₹"
                big
                value={customStr}
                onChange={(v) => setCustomStr(v.replace(/[^0-9.]/g, ''))}
                inputMode="decimal"
                placeholder={String(auto)}
                autoFocus={interactive && !p.customPrice}
                error={customErr}
              />
            </div>
          )}
        </div>

        {/* Summary */}
        <div className="rounded-[22px] border border-dashed border-line px-4 py-3.5">
          <div className="tnum flex items-center justify-between text-[14px] text-ink-2">
            <span>
              {qtyErr ? '—' : fmtQty(qty, product.unit, product.customUnit).replace('× ', '')} × {inr(rate)}
              {unitSuffix(product.unit, product.customUnit)}
            </span>
            <span className={cx(custom && !customErr && 'text-ink-3 line-through')}>{inr(auto)}</span>
          </div>
          {hit && !custom && (
            <div className="mt-2">
              <span className="inline-flex items-center gap-1 rounded-full bg-warn-soft px-2.5 py-1 text-[12px] font-bold text-warn">
                <Sparkles size={12} /> Offer applied: {fmtQty(hit.qty, product.unit)} for {inr(hit.price)}
              </span>
            </div>
          )}
          {custom && !customErr && auto > 0 && customVal !== auto && (
            <p className="tnum mt-1 text-right text-[12px] font-semibold text-primary">
              {customVal < auto ? `${inr(auto - customVal)} off (${Math.round(((auto - customVal) / auto) * 100)}%)` : `${inr(customVal - auto)} above calculated`}
            </p>
          )}
          <div className="mt-2 flex items-end justify-between border-t border-line/70 pt-2.5">
            <span className="text-[14px] font-semibold">{custom ? 'Customer pays' : 'Total'}</span>
            <span className="tnum text-[26px] leading-none font-bold tracking-[-0.02em]">{inr(final)}</span>
          </div>
        </div>

        {p.fromCat && (
          <button
            type="button"
            onClick={() => nav.dialog('catRemove', { catId: p.fromCat, productId: product.id })}
            className="flex min-h-12 w-full items-center justify-center gap-2 text-[13px] font-semibold text-ink-2"
          >
            <FolderMinus size={16} /> Remove from {s.categories.find((c) => c.id === p.fromCat)?.name}
          </button>
        )}
      </div>
      {askQty && (
        <Dialog
          icon={TriangleAlert}
          tone="warn"
          title="Keep the custom total?"
          actions={
            <>
              <Btn variant="text" onClick={() => setAskQty(false)}>
                Cancel
              </Btn>
              <Btn
                variant="outline"
                onClick={() => {
                  setAskQty(false)
                  setCustom(false)
                  if (line) act.updateLine(line.id, { qty, rate, custom: null })
                  nav.closeSheet()
                }}
              >
                Recalculate Price
              </Btn>
              <Btn onClick={() => (setAskQty(false), submit(true))}>Keep Custom Total</Btn>
            </>
          }
        >
          The quantity changed after you set a custom total.
          <br />
          <b className="text-ink">Keep Custom Total</b> charges the same final amount. <b className="text-ink">Recalculate Price</b> uses the normal rate and any quantity offer.
        </Dialog>
      )}
    </Sheet>
  )
}

/* ------------------------------------------------------------------ */
/* Category sheets & dialogs                                           */
/* ------------------------------------------------------------------ */

function CatCreate({ p }: { p?: { name?: string } }) {
  const { set, nav, interactive } = useApp()
  const [name, setName] = useState(p?.name ?? '')
  const [def, setDef] = useState(false)
  const [err, setErr] = useState('')
  const create = () => {
    const n = name.trim()
    if (!n) return setErr('Give the category a name')
    const id = `cat-${Date.now().toString(36)}`
    set((x) => {
      if (x.categories.some((c) => c.name.toLowerCase() === n.toLowerCase())) return x
      return { ...x, categories: [...x.categories, { id, name: n }], activeCat: id, defaultCat: def ? id : x.defaultCat }
    })
    nav.sheet('catAddProducts', { catId: id, fresh: true })
  }
  return (
    <Sheet
      title="New category"
      sub="Group products for faster billing"
      footer={
        <Btn size="lg" full trailing={ArrowRight} onClick={create}>
          Create and add items
        </Btn>
      }
    >
      <div className="space-y-3">
        <Field label="Category name" value={name} onChange={(v) => (setName(v), setErr(''))} placeholder="e.g. Fruits" autoFocus={interactive} error={err} />
        <div className="flex flex-wrap gap-2">
          {['Fruits', 'Dairy', 'Snacks', 'Fish', "Today's offers"].map((c) => (
            <Choice key={c} active={name === c} onClick={() => setName(c)}>
              {c}
            </Choice>
          ))}
        </div>
        <div className="flex items-center gap-3 rounded-[20px] bg-surface p-3.5 shadow-e1">
          <Star size={20} className="text-warn" />
          <div className="flex-1">
            <p className="text-[14px] font-semibold">Open this category on start</p>
            <p className="text-[12px] text-ink-3">Makes it the default instead of All</p>
          </div>
          <Toggle on={def} onChange={setDef} label="Set as default" />
        </div>
      </div>
    </Sheet>
  )
}

function CatMenu({ p }: { p: { catId: string } }) {
  const { s, set, nav } = useApp()
  const c = s.categories.find((x) => x.id === p.catId) ?? s.categories[0]
  const isAll = c.id === 'all'
  const isDef = s.defaultCat === c.id
  const count = isAll ? s.products.length : s.products.filter((x) => x.cats.includes(c.id)).length
  const makeDefault = () => {
    set((x) => ({ ...x, defaultCat: c.id }))
    nav.closeSheet()
    nav.toast(`${c.name} will open when the app starts`)
  }
  return (
    <Sheet title={c.name} sub={`${count} products${isDef ? ' · Default category' : ''}`}>
      <div className="overflow-hidden rounded-[24px] bg-surface shadow-e1">
        {!isAll && <Row icon={Pencil} title="Rename category" onClick={() => nav.sheet('catRename', { catId: c.id })} />}
        <Row
          icon={Star}
          iconBg="var(--p-yellow)"
          title={isDef ? 'Default category' : 'Set as default'}
          sub={isDef ? 'Opens automatically on start' : 'Open this category when the app starts'}
          onClick={isDef ? undefined : makeDefault}
          trailing={isDef ? <Check size={20} className="text-primary" /> : undefined}
        />
        <Row icon={GripVertical} title="Reorder categories" onClick={() => nav.sheet('catReorder')} />
        {!isAll && <Row icon={Plus} title="Add existing items" onClick={() => nav.sheet('catAddProducts', { catId: c.id })} />}
      </div>
      {isAll ? (
        <div className="mt-3">
          <Note icon={Lock}>All always shows every product. It can't be renamed or deleted.</Note>
        </div>
      ) : (
        <div className="mt-3 overflow-hidden rounded-[24px] bg-surface shadow-e1">
          <Row icon={Trash2} danger title="Delete category" sub="Products are kept" onClick={() => nav.dialog('catDelete', { catId: c.id })} />
        </div>
      )}
    </Sheet>
  )
}

function CatRename({ p }: { p: { catId: string } }) {
  const { s, set, nav, interactive } = useApp()
  const c = s.categories.find((x) => x.id === p.catId) ?? s.categories[1]
  const [name, setName] = useState(c.name)
  return (
    <Sheet
      title="Rename category"
      footer={
        <Btn
          size="lg"
          full
          disabled={!name.trim()}
          onClick={() => {
            set((x) => ({ ...x, categories: x.categories.map((k) => (k.id === c.id ? { ...k, name: name.trim() } : k)) }))
            nav.closeSheet()
            nav.toast('Category renamed')
          }}
        >
          Save name
        </Btn>
      }
    >
      <Field label="Category name" value={name} onChange={setName} autoFocus={interactive} hint="Products inside stay the same." />
    </Sheet>
  )
}

function CatReorder() {
  const { s, set, nav } = useApp()
  const [order, setOrder] = useState(s.categories.filter((c) => c.id !== 'all'))
  const [drag, setDrag] = useState<number | null>(null)
  return (
    <Sheet
      title="Reorder categories"
      sub="Drag the handle to move"
      footer={
        <Btn
          size="lg"
          full
          onClick={() => {
            set((x) => ({ ...x, categories: [x.categories[0], ...order] }))
            nav.closeSheet()
          }}
        >
          Done
        </Btn>
      }
    >
      <div className="space-y-2">
        <div className="flex h-14 items-center gap-3 rounded-[20px] bg-surface-2 px-4 text-ink-3">
          <Lock size={18} />
          <span className="flex-1 text-[15px] font-semibold">All</span>
          <span className="text-[12px]">Always first</span>
        </div>
        {order.map((c, i) => (
          <div
            key={c.id}
            draggable
            onDragStart={() => setDrag(i)}
            onDragEnd={() => setDrag(null)}
            onDragOver={(e) => {
              e.preventDefault()
              if (drag === null || drag === i) return
              const n = [...order]
              const [m] = n.splice(drag, 1)
              n.splice(i, 0, m)
              setOrder(n)
              setDrag(i)
            }}
            className={cx('flex h-14 cursor-grab items-center gap-3 rounded-[20px] bg-surface px-4 shadow-e1 transition-shadow', drag === i && 'shadow-e3 ring-2 ring-primary')}
          >
            <GripVertical size={20} className="text-ink-3" />
            <span className="flex-1 text-[15px] font-semibold">{c.name}</span>
            {s.defaultCat === c.id && <Star size={14} fill="currentColor" strokeWidth={0} className="text-warn" />}
            <span className="text-[12px] text-ink-3">{s.products.filter((x) => x.cats.includes(c.id)).length} items</span>
          </div>
        ))}
      </div>
    </Sheet>
  )
}

function CatDelete({ p }: { p: { catId: string } }) {
  const { s, set, nav } = useApp()
  const c = s.categories.find((x) => x.id === p.catId) ?? s.categories[1]
  const count = s.products.filter((x) => x.cats.includes(c.id)).length
  return (
    <Dialog
      icon={Trash2}
      tone="danger"
      title={`Delete “${c.name}”?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Cancel
          </Btn>
          <Btn
            variant="danger"
            onClick={() => {
              set((x) => ({
                ...x,
                categories: x.categories.filter((k) => k.id !== c.id),
                products: x.products.map((pr) => ({ ...pr, cats: pr.cats.filter((k) => k !== c.id) })),
                activeCat: x.activeCat === c.id ? 'all' : x.activeCat,
                defaultCat: x.defaultCat === c.id ? 'all' : x.defaultCat,
                sheet: null,
                dialog: null,
              }))
              nav.toast(`${c.name} deleted · ${count} products kept`)
            }}
          >
            Delete category
          </Btn>
        </>
      }
    >
      Only the category is removed. Its {count} products stay in All and in any other categories.
      {s.defaultCat === c.id && ' All will become the default again.'}
    </Dialog>
  )
}

function CatRemove({ p }: { p: { catId: string; productId: string } }) {
  const { s, set, nav } = useApp()
  const c = s.categories.find((x) => x.id === p.catId) ?? s.categories[2]
  const pr = s.products.find((x) => x.id === p.productId) ?? s.products[0]
  return (
    <Dialog
      icon={FolderMinus}
      title={`Remove from ${c.name}?`}
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Keep
          </Btn>
          <Btn
            variant="tonal"
            onClick={() => {
              set((x) => ({
                ...x,
                products: x.products.map((k) => (k.id === pr.id ? { ...k, cats: k.cats.filter((q) => q !== c.id) } : k)),
                sheet: null,
                dialog: null,
              }))
              nav.toast(`${pr.name} removed from ${c.name}`)
            }}
          >
            Remove
          </Btn>
        </>
      }
    >
      <b className="text-ink">{pr.name}</b> stays in your store and in All. It's only removed from this category.
    </Dialog>
  )
}

export function CatAddProducts({ p }: { p: { catId: string; fresh?: boolean; preselect?: string[] } }) {
  const { s, set, nav } = useApp()
  const c = s.categories.find((x) => x.id === p.catId) ?? { id: p.catId, name: 'Category' }
  const [q, setQ] = useState('')
  const [sel, setSel] = useState<string[]>(p.preselect ?? s.products.filter((x) => x.cats.includes(c.id)).map((x) => x.id))
  const list = s.products.filter((x) => x.name.toLowerCase().includes(q.toLowerCase()))
  const before = s.products.filter((x) => x.cats.includes(c.id)).map((x) => x.id)
  const added = sel.filter((x) => !before.includes(x)).length
  const removed = before.filter((x) => !sel.includes(x)).length
  return (
    <Sheet
      tall
      title={`Add items to ${c.name}`}
      sub={`${sel.length} selected`}
      footer={
        <Btn
          size="lg"
          full
          icon={Check}
          onClick={() => {
            set((x) => ({
              ...x,
              products: x.products.map((k) => {
                const has = k.cats.includes(c.id)
                const want = sel.includes(k.id)
                return has === want ? k : { ...k, cats: want ? [...k.cats, c.id] : k.cats.filter((z) => z !== c.id) }
              }),
              activeCat: c.id,
            }))
            nav.closeSheet()
            if (added || removed) nav.toast([added && `${added} added`, removed && `${removed} removed`].filter(Boolean).join(' · '))
          }}
        >
          Done{added ? ` · Add ${added}` : ''}
        </Btn>
      }
    >
      <div className="sticky top-0 z-10 -mx-5 bg-bg px-5 pb-3">
        <SearchField value={q} onChange={setQ} placeholder="Search your products" />
        <p className="mt-2 flex items-center gap-1.5 px-1 text-[12px] text-ink-3">
          <Info size={13} /> Unticking only removes from {c.name}. Products are never deleted here.
        </p>
      </div>
      <div className="space-y-2">
        {list.map((pr) => {
          const on = sel.includes(pr.id)
          return (
            <button
              key={pr.id}
              type="button"
              onClick={() => setSel(on ? sel.filter((x) => x !== pr.id) : [...sel, pr.id])}
              className={cx('press flex w-full items-center gap-3 rounded-[24px] p-1.5 pr-3 text-left', on ? 'bg-primary-soft' : 'bg-surface shadow-e1')}
            >
              <span className="grid h-12 w-12 shrink-0 place-items-center rounded-full" style={{ background: pillBg(pr.color), color: pillInk(pr.color) }}>
                <ProductVisual v={pr.visual} size={pr.visual.kind === 'image' ? 48 : 36} ring={false} name={pr.name} />
              </span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[14px] font-semibold">{pr.name}</span>
                <span className="tnum block text-[12px] text-ink-3">
                  {inr(pr.price)}
                  {unitSuffix(pr.unit, pr.customUnit)}
                </span>
              </span>
              <span className={cx('grid h-6 w-6 place-items-center rounded-[8px] border-2', on ? 'border-primary bg-primary text-on-primary' : 'border-ink-3')}>
                {on && <Check size={15} strokeWidth={3} />}
              </span>
            </button>
          )
        })}
      </div>
    </Sheet>
  )
}

function Overflow() {
  const { s, set, nav } = useApp()
  return (
    <Sheet title={s.store.appName} sub="Quick actions">
      <div className="overflow-hidden rounded-[24px] bg-surface shadow-e1">
        {s.barcode.enabled && <Row icon={ScanBarcode} title="Scan barcode" onClick={() => nav.openScanner('bill')} />}
        <Row icon={StoreIcon} title="Store details" onClick={() => nav.openSettings('set-store')} />
        <Row icon={Palette} title="Theme & branding" onClick={() => nav.openSettings('set-appearance')} />
        <Row icon={CloudUpload} title="Back up now" sub={s.lastBackup} onClick={() => nav.openSettings('set-backup')} />
        <Row
          icon={s.theme === 'dark' ? Sparkles : Sparkles}
          title={s.theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
          onClick={() => set((x) => ({ ...x, theme: x.theme === 'dark' ? 'light' : 'dark', sheet: null }))}
        />
      </div>
      <div className="mt-3 overflow-hidden rounded-[24px] bg-surface shadow-e1">
        <Row icon={Trash2} danger title="Clear current bill" sub={s.cart.length ? `${s.cart.length} items` : 'Bill is empty'} onClick={s.cart.length ? () => nav.dialog('clearCart') : undefined} />
      </div>
    </Sheet>
  )
}

function ClearCart() {
  const { set, nav } = useApp()
  return (
    <Dialog
      icon={TriangleAlert}
      tone="danger"
      title="Clear current bill?"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Cancel
          </Btn>
          <Btn
            variant="danger"
            onClick={() => {
              set((x) => ({ ...x, cart: [], discount: null, dialog: null, sheet: null, stack: [] }))
              nav.toast('Bill cleared')
            }}
          >
            Clear bill
          </Btn>
        </>
      }
    >
      All items in the current bill will be removed. Saved bills in History are not affected.
    </Dialog>
  )
}

export const tabs = { billing: BillingTab }
export const sheets = {
  qty: QtySheet,
  catCreate: CatCreate,
  catMenu: CatMenu,
  catRename: CatRename,
  catReorder: CatReorder,
  catAddProducts: CatAddProducts,
  overflow: Overflow,
}
export const dialogs = { catDelete: CatDelete, catRemove: CatRemove, clearCart: ClearCart }
