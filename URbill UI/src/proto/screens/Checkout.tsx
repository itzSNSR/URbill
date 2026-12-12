import { useState } from 'react'
import {
  ArrowRight,
  Banknote,
  Bluetooth,
  CircleCheck,
  Clock,
  Copy,
  CreditCard,
  Eye,
  EyeOff,
  FileText,
  Image as ImageIcon,
  Mail,
  MessageCircle,
  MessageSquare,
  Pencil,
  Percent,
  Plus,
  Printer,
  QrCode,
  ReceiptText,
  Share2,
  ShieldAlert,
  ShoppingBasket,
  Smartphone,
  Trash2,
  User,
  Download,
  Tag,
  Info,
} from 'lucide-react'
import { type Bill, autoTotal, cartSubtotal, fmtQty, inr, isWeighted, lineTotal, unitSuffix, type CartLine } from '../data'
import { type AppState, discountAmount, grandTotal, hasTax, taxIdText, taxParts, taxPartsFor, useApp } from '../state'
import {
  Btn,
  Card,
  Checkbox,
  Chip,
  Toggle,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  ProductVisual,
  QtyStepper,
  Screen,
  Sheet,
  StoreLogo,
  TopBar,
  cx,
  pillBg,
  pillInk,
} from '../ui'

const nextNo = (s: AppState) => `${s.billPrefix}${Math.max(1048, ...s.bills.map((b) => Number(b.no.replace(/\D/g, '')) || 0)) + 1}`

function LineCard({ l, onEdit, compact }: { l: CartLine; onEdit?: () => void; compact?: boolean }) {
  const { act } = useApp()
  const auto = autoTotal(l.qty, l.rate, l.rules)
  const weighted = isWeighted(l.unit)
  const step = weighted ? (l.unit === 'kg' || l.unit === 'L' ? 0.25 : 1) : 1
  return (
    <div className="rounded-[22px] bg-surface p-2 shadow-e1">
      <button type="button" onClick={onEdit} className="flex w-full items-center gap-3 text-left">
        <span className="grid h-12 w-12 shrink-0 place-items-center rounded-full" style={{ background: pillBg(l.color), color: pillInk(l.color) }}>
          <ProductVisual v={l.visual} size={l.visual.kind === 'image' ? 48 : 34} ring={false} name={l.name} />
        </span>
        <span className="min-w-0 flex-1">
          <span className="block truncate text-[15px] font-semibold">{l.name}</span>
          <span className="tnum block text-[12.5px] text-ink-3">
            {fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')}
            {weighted || l.qty !== 1 ? ` × ${inr(l.rate)}${unitSuffix(l.unit, l.customUnit)}` : ''}
          </span>
        </span>
        <span className="pr-2 text-right">
          <span className="tnum block text-[16px] font-bold">{inr(lineTotal(l))}</span>
          {l.custom !== null && <span className="tnum block text-[11.5px] text-ink-3 line-through">{inr(auto)}</span>}
        </span>
      </button>
      {!compact && (
        <div className="mt-2 flex items-center gap-1.5 pl-[60px]">
          <QtyStepper
            small
            value={fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')}
            onDec={() => (l.custom !== null ? onEdit?.() : act.stepLine(l.id, -step))}
            onInc={() => (l.custom !== null ? onEdit?.() : act.updateLine(l.id, { qty: Math.round((l.qty + step) * 1000) / 1000 }))}
          />
          {l.custom !== null && <Chip tone="green" icon={Tag}>Custom</Chip>}
          <span className="flex-1" />
          <button
            type="button"
            onClick={onEdit}
            className="flex h-9 shrink-0 items-center gap-1 whitespace-nowrap rounded-full bg-surface-2 px-2.5 text-[11.5px] font-semibold text-ink-2"
          >
            <Pencil size={13} /> Edit Price
          </button>
          <IconBtn icon={Trash2} label="Remove item" size={36} className="text-danger" onClick={() => act.removeLine(l.id)} />
        </div>
      )}
    </div>
  )
}

function Totals({ s, big }: { s: AppState; big?: boolean }) {
  const { nav, set } = useApp()
  const sub = cartSubtotal(s.cart)
  const disc = discountAmount(s)
  const taxes = taxParts(s)
  return (
    <div className="tnum space-y-2 text-[14px]">
      <div className="flex justify-between text-ink-2">
        <span>Subtotal · {s.cart.length} items</span>
        <span>{inr(sub, true)}</span>
      </div>
      <div className="flex items-center justify-between">
        <span className="flex items-center gap-1.5 text-ink-2">
          Discount
          {s.discount?.kind === 'pct' && <span className="text-[12px] text-ink-3">({s.discount.value}%)</span>}
        </span>
        <span className="flex items-center gap-2">
          <span className={cx('font-semibold', disc ? 'text-primary' : 'text-ink-3')}>{disc ? `− ${inr(disc, true)}` : 'Off'}</span>
          <Toggle
            on={!!s.discount}
            label="Discount"
            onChange={(v) => set((x) => ({ ...x, discount: v ? (x.discount ?? { kind: 'pct', value: 5 }) : null }))}
          />
        </span>
      </div>
      {s.discount && (
        <button type="button" onClick={() => nav.sheet('discount')} className="flex w-full items-center justify-between text-left">
          <span className="flex items-center gap-1.5 text-[12px] text-ink-3">
            <Pencil size={13} className="text-primary" /> Change discount
          </span>
          <span className="flex h-6 items-center rounded-full bg-primary-soft px-2 text-[11px] font-semibold text-on-primary-soft">
            {s.discount.kind === 'pct' ? `${s.discount.value}%` : 'Manual ₹'}
          </span>
        </button>
      )}
      {taxes.map((t) => (
        <div key={t.key} className="flex justify-between text-ink-2">
          <span>{t.name} {t.rate}%</span>
          <span>{inr(t.amount, true)}</span>
        </div>
      ))}
      <div className="flex items-end justify-between border-t border-dashed border-line pt-2.5">
        <span className="font-bold">Grand total</span>
        <span className={cx('font-bold tracking-[-0.02em]', big ? 'text-[28px] leading-none' : 'text-[20px]')}>{inr(grandTotal(s), true)}</span>
      </div>
    </div>
  )
}

function Cart() {
  const { s, nav } = useApp()
  if (!s.cart.length)
    return (
      <Screen header={<TopBar title="Current bill" onBack={nav.pop} />}>
        <div className="pt-16">
          <EmptyState icon={ShoppingBasket} tone={1} title="Your bill is empty" body="Tap products on the billing screen to add them. Weighted items ask for the quantity." action={<Btn icon={ArrowRight} onClick={nav.pop}>Back to billing</Btn>} />
        </div>
      </Screen>
    )
  return (
    <Screen
      header={<TopBar title="Current bill" sub={`${nextNo(s)} · ${s.cart.length} items`} onBack={nav.pop} />}
      footer={
        <div className="flex gap-2">
          <Btn variant="outline" size="lg" icon={Plus} onClick={nav.pop}>
            Add More Items
          </Btn>
          <Btn size="lg" className="flex-1" trailing={ArrowRight} onClick={() => nav.push('checkout')}>
            Checkout · <span className="tnum">{inr(grandTotal(s))}</span>
          </Btn>
        </div>
      }
    >
      <div className="space-y-2.5 px-3 pt-3">
        {s.cart.map((l) => (
          <LineCard key={l.id} l={l} onEdit={() => nav.sheet('qty', { productId: l.productId, lineId: l.id })} />
        ))}
        <div className="flex items-center justify-between px-2 pt-1">
          <p className="text-[12px] text-ink-3">Tap an item to change its quantity or set a custom price.</p>
          <button
            type="button"
            onClick={() => nav.dialog('clearCart')}
            className="flex h-8 shrink-0 items-center gap-1 rounded-full px-2 text-[12px] font-semibold text-danger"
          >
            <Trash2 size={13} /> Remove All
          </button>
        </div>
        <Card className="mt-2">
          <Totals s={s} />
        </Card>
      </div>
    </Screen>
  )
}

const METHODS = [
  { id: 'cash' as const, label: 'Cash', sub: 'Paid now', icon: Banknote, bg: 'var(--p-mint)' },
  { id: 'upi' as const, label: 'UPI', sub: 'Any UPI app', icon: Smartphone, bg: 'var(--p-blue)' },
  { id: 'credit' as const, label: 'Credit', sub: 'Pay later', icon: Clock, bg: 'var(--p-peach)' },
  { id: 'custom' as const, label: 'Custom', sub: 'Card / other', icon: CreditCard, bg: 'var(--p-lavender)' },
]

function Checkout() {
  const { s, set, nav, act, interactive } = useApp()
  const total = grandTotal(s)
  const received = Number(s.cashReceived)
  const change = received - total
  const roundUps = [Math.ceil(total / 10) * 10, Math.ceil(total / 100) * 100, Math.ceil(total / 500) * 500, 2000].filter((v, i, a) => v >= total && a.indexOf(v) === i).slice(0, 3)
  const c = s.customer
  const methods = METHODS.filter((m) => s.methods[m.id])
  return (
    <Screen
      header={<TopBar title="Checkout" sub={`Bill ${nextNo(s)}`} onBack={nav.pop} />}
      footer={
        s.payMethod === 'cash' ? (
          <Btn size="lg" full icon={CircleCheck} disabled={!!s.cashReceived && change < 0} onClick={() => act.complete('cash', 'paid')}>
            Confirm cash · <span className="tnum">{inr(total)}</span>
          </Btn>
        ) : s.payMethod === 'upi' ? (
          <Btn size="lg" full trailing={ArrowRight} onClick={() => (set((x) => ({ ...x, qrVisible: false })), nav.push('upi'))}>
            Continue to UPI · <span className="tnum">{inr(total)}</span>
          </Btn>
        ) : s.payMethod === 'custom' ? (
          <Btn
            size="lg"
            full
            icon={CreditCard}
            disabled={!s.customPayName.trim()}
            onClick={() => act.complete('custom', 'paid', undefined, false, s.customPayName)}
          >
            Record {s.customPayName.trim() || 'payment'} · <span className="tnum">{inr(total)}</span>
          </Btn>
        ) : (
          <Btn
            size="lg"
            full
            icon={Clock}
            disabled={Number(s.creditPaid) > total}
            onClick={() => act.complete('credit', 'unpaid')}
          >
            Record Credit Bill · <span className="tnum">{inr(total - (Number(s.creditPaid) || 0))} due</span>
          </Btn>
        )
      }
    >
      <div className="space-y-4 px-3 pt-3">
        {/* customer */}
        <button type="button" onClick={() => nav.sheet('customer')} className="press flex w-full items-center gap-3 rounded-[24px] bg-surface p-3 text-left shadow-e1">
          <span className="grid h-11 w-11 place-items-center rounded-full bg-lavender">
            <User size={20} />
          </span>
          {c.name || c.phone ? (
            <span className="min-w-0 flex-1">
              <span className="block truncate text-[15px] font-semibold">{c.name || 'Customer'}</span>
              <span className="flex items-center gap-1.5 text-[12.5px] text-ink-3">
                {c.phone}
                {(c.sameWa ? c.phone : c.wa) && (
                  <span className="inline-flex items-center gap-0.5 font-semibold text-primary">
                    <MessageCircle size={12} /> WhatsApp
                  </span>
                )}
              </span>
            </span>
          ) : (
            <span className="flex-1">
              <span className="block text-[15px] font-semibold">Add customer</span>
              <span className="block text-[12.5px] text-ink-3">Optional · name and WhatsApp number</span>
            </span>
          )}
          <span className="text-[13px] font-semibold text-primary">{c.name || c.phone ? 'Edit' : 'Add'}</span>
        </button>

        {/* summary */}
        <Card>
          <div className="tnum mb-3 space-y-1.5 border-b border-line/70 pb-3 text-[13.5px]">
            {s.cart.map((l) => (
              <div key={l.id} className="flex gap-2">
                <span className="min-w-0 flex-1 truncate">{l.name}</span>
                <span className="text-ink-3">{fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '×')}</span>
                <span className="w-[72px] text-right font-medium">{inr(lineTotal(l))}</span>
              </div>
            ))}
          </div>
          <Totals s={s} big />
        </Card>

        {/* methods */}
        <div>
          <p className="mb-2 px-1 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">Payment method</p>
          <div className="grid grid-cols-2 gap-2">
            {methods.map(({ id, label, sub, icon: I, bg }) => {
              const on = s.payMethod === id
              return (
                <button
                  key={id}
                  type="button"
                  role="radio"
                  aria-checked={on}
                  onClick={() =>
                    set((x) => ({
                      ...x,
                      payMethod: id,
                      customPayName: id === 'custom' && !x.customPayName ? (x.customPayMethods[0] ?? '') : x.customPayName,
                    }))
                  }
                  className={cx('press relative flex flex-col items-start rounded-[22px] p-3 text-left', on ? 'bg-surface shadow-e2 ring-[2.5px] ring-primary' : 'bg-surface shadow-e1')}
                >
                  <span className="grid h-10 w-10 place-items-center rounded-full" style={{ background: bg }}>
                    <I size={19} />
                  </span>
                  <span className="mt-2 text-[15px] font-bold">{label}</span>
                  <span className="text-[11.5px] text-ink-3">{sub}</span>
                  {on && <CircleCheck size={18} className="absolute top-2.5 right-2.5 text-primary" fill="var(--app-primary-soft)" />}
                </button>
              )
            })}
          </div>
        </div>

        {s.payMethod === 'cash' && (
          <Card className="anim-fade space-y-3">
            <Field label="Amount received" optional prefix="₹" value={s.cashReceived} onChange={(v) => set((x) => ({ ...x, cashReceived: v.replace(/[^0-9.]/g, '') }))} inputMode="decimal" placeholder={String(total)} error={!!s.cashReceived && change < 0 && `${inr(-change)} short of the bill amount`} />
            <div className="flex flex-wrap gap-2">
              <Choice active={received === total} onClick={() => set((x) => ({ ...x, cashReceived: String(total) }))}>
                Exact
              </Choice>
              {roundUps.map((v) => (
                <Choice key={v} active={received === v} onClick={() => set((x) => ({ ...x, cashReceived: String(v) }))}>
                  {inr(v)}
                </Choice>
              ))}
            </div>
            {!!s.cashReceived && change >= 0 && (
              <div className="anim-fade flex items-center justify-between rounded-[18px] bg-primary-soft px-4 py-3 text-on-primary-soft">
                <span className="text-[14px] font-semibold">Change to return</span>
                <span className="tnum text-[22px] font-bold">{inr(change)}</span>
              </div>
            )}
          </Card>
        )}
        {s.payMethod === 'upi' && (
          <Note icon={QrCode}>The customer can pay with your shop's printed QR. You can also show a QR with the amount on the next screen.</Note>
        )}
        {s.payMethod === 'custom' && (
          <div className="anim-fade space-y-2">
            <Card className="space-y-3">
              <Field
                label="Payment name"
                value={s.customPayName}
                onChange={(v) => set((x) => ({ ...x, customPayName: v.slice(0, 30) }))}
                placeholder="Credit Card"
                hint="Example: Credit Card, Bank transfer or Wallet. It is saved for next time."
                autoFocus={interactive && !s.customPayName}
              />
              {s.customPayMethods.length > 0 && (
                <div>
                  <p className="mb-1.5 text-[11px] font-semibold tracking-wide text-ink-3 uppercase">Saved payments</p>
                  <div className="flex flex-wrap gap-2">
                    {s.customPayMethods.map((m) => (
                      <Choice key={m} active={s.customPayName === m} onClick={() => set((x) => ({ ...x, customPayName: m }))}>
                        {m}
                      </Choice>
                    ))}
                  </div>
                </div>
              )}
              <Note icon={Info}>
                This records the bill as paid with your own method. The app does not check the card or bank.
              </Note>
            </Card>
          </div>
        )}
        {s.payMethod === 'credit' && (
          <div className="anim-fade space-y-2">
            <Card className="space-y-3">
              <p className="text-[13px] font-semibold text-ink-2">Credit bill</p>
              <div className="tnum grid grid-cols-2 gap-2 text-[13px]">
                <div className="rounded-[16px] bg-surface-2 p-3">
                  <p className="text-[11.5px] text-ink-3">Total amount</p>
                  <p className="text-[18px] font-bold">{inr(total)}</p>
                </div>
                <div className="rounded-[16px] bg-surface-2 p-3">
                  <p className="text-[11.5px] text-ink-3">Outstanding</p>
                  <p className="text-[18px] font-bold text-primary">{inr(Math.max(0, total - (Number(s.creditPaid) || 0)))}</p>
                </div>
              </div>
              <Field
                label="Amount paid now"
                optional
                prefix="₹"
                value={s.creditPaid}
                onChange={(v) => set((x) => ({ ...x, creditPaid: v.replace(/[^0-9.]/g, '') }))}
                inputMode="decimal"
                placeholder="0"
                error={Number(s.creditPaid) > total ? 'Amount paid cannot be more than the bill' : ''}
              />
              <div className="flex flex-wrap gap-2">
                <Choice active={s.creditPaid === '0'} onClick={() => set((x) => ({ ...x, creditPaid: '0' }))}>Pay later</Choice>
                <Choice active={Number(s.creditPaid) > 0 && Number(s.creditPaid) < total} onClick={() => set((x) => ({ ...x, creditPaid: String(Math.round(total / 2)) }))}>Half now</Choice>
                <Choice active={Number(s.creditPaid) === total} onClick={() => set((x) => ({ ...x, creditPaid: String(total) }))}>Full now</Choice>
              </div>
            </Card>
            <Note tone="amber" icon={Clock}>
              <b>Credit is not a confirmed payment.</b> {c.name ? `${c.name} owes ` : 'Outstanding credit increases by '}
              {inr(Math.max(0, total - (Number(s.creditPaid) || 0)))}. Settle it later from History.
            </Note>
            {!c.name && (
              <Btn variant="tonal" size="sm" icon={User} onClick={() => nav.sheet('customer')}>
                Add customer name to track credit
              </Btn>
            )}
          </div>
        )}
      </div>
    </Screen>
  )
}

function CustomerSheet() {
  const { s, set, interactive } = useApp()
  const [c, setC] = useState(s.customer)
  const recents = [
    { name: 'Anil Kumar', phone: '98470 12345' },
    { name: 'Fathima Stores', phone: '94461 77881' },
    { name: 'Priya Menon', phone: '90480 22113' },
  ]
  const save = (v = c) => {
    set((x) => ({ ...x, customer: v, sheet: null }))
  }
  return (
    <Sheet
      title="Customer details"
      sub="Optional. Only a name and WhatsApp number."
      footer={
        <div className="flex gap-2">
          <Btn variant="outline" size="lg" onClick={() => save({ name: '', phone: '', wa: '', sameWa: true })}>
            Skip
          </Btn>
          <Btn size="lg" className="flex-1" onClick={() => save()}>
            Save details
          </Btn>
        </div>
      }
    >
      <div className="no-scrollbar -mx-5 mb-4 flex gap-2 overflow-x-auto px-5">
        {recents.map((r) => (
          <Choice key={r.name} active={c.name === r.name} onClick={() => setC({ ...c, ...r })}>
            <User size={14} /> {r.name}
          </Choice>
        ))}
      </div>
      <div className="space-y-3">
        <Field label="Customer name" optional value={c.name} onChange={(v) => setC({ ...c, name: v })} placeholder="Name" autoFocus={interactive} />
        <Field
          label="WhatsApp number"
          optional
          value={c.phone}
          onChange={(v) => setC({ ...c, phone: v.replace(/[^0-9 ]/g, ''), wa: '' })}
          placeholder="98470 00000"
          inputMode="tel"
          prefix="+91"
          icon={MessageCircle}
          hint="Used only to send the bill on WhatsApp. No SMS is sent by the app."
        />
        <Note icon={Info}>Both fields are optional. If you leave them empty, the customer section is hidden on the receipt.</Note>
      </div>
    </Sheet>
  )
}

function DiscountSheet() {
  const { s, set, interactive } = useApp()
  const [kind, setKind] = useState<'flat' | 'pct'>(s.discount?.kind ?? 'flat')
  const [val, setVal] = useState(s.discount ? String(s.discount.value) : '')
  const sub = cartSubtotal(s.cart)
  const n = Number(val)
  const amt = kind === 'flat' ? n : Math.round(sub * n) / 100
  const err = val && (!(n > 0) || amt > sub || (kind === 'pct' && n > 100)) ? 'Discount cannot be more than the bill' : ''
  return (
    <Sheet
      title="Discount"
      sub={`Subtotal ${inr(sub)}`}
      footer={
        <div className="flex gap-2">
          {s.discount && (
            <Btn variant="dangerTonal" size="lg" onClick={() => set((x) => ({ ...x, discount: null, sheet: null }))}>
              Remove
            </Btn>
          )}
          <Btn size="lg" className="flex-1" disabled={!val || !!err} onClick={() => set((x) => ({ ...x, discount: { kind, value: n }, sheet: null }))}>
            Apply · new total <span className="tnum">{inr(Math.max(0, sub - (err ? 0 : amt)))}</span>
          </Btn>
        </div>
      }
    >
      <div className="mb-4 grid grid-cols-2 rounded-full bg-surface-2 p-1">
        {(['flat', 'pct'] as const).map((k) => (
          <button key={k} type="button" onClick={() => setKind(k)} className={cx('flex h-11 items-center justify-center gap-1.5 rounded-full text-[14px] font-bold', kind === k ? 'bg-surface shadow-e1' : 'text-ink-3')}>
            {k === 'flat' ? '₹ Amount' : <><Percent size={15} /> Percent</>}
          </button>
        ))}
      </div>
      <Field big prefix={kind === 'flat' ? '₹' : undefined} suffix={kind === 'pct' ? '%' : undefined} value={val} onChange={(v) => setVal(v.replace(/[^0-9.]/g, ''))} inputMode="decimal" placeholder="0" autoFocus={interactive} error={err} />
      <div className="mt-3 flex gap-2">
        {(kind === 'flat' ? [10, 20, 50, 100] : [2, 5, 10, 15]).map((v) => (
          <Choice key={v} active={n === v} onClick={() => setVal(String(v))}>
            {kind === 'flat' ? inr(v) : `${v}%`}
          </Choice>
        ))}
      </div>
      {val && !err && <p className="tnum mt-3 px-1 text-[13px] text-primary">Customer saves {inr(amt)}</p>}
    </Sheet>
  )
}

/* deterministic illustrative QR */
export function DemoQR({ size = 200, seed = 7 }: { size?: number; seed?: number }) {
  const n = 25
  let x = seed * 9301 + 49297
  const rnd = () => ((x = (x * 9301 + 49297) % 233280) / 233280)
  const cells: [number, number][] = []
  const finder = (r: number, c: number) => (r < 7 && c < 7) || (r < 7 && c >= n - 7) || (r >= n - 7 && c < 7)
  for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (!finder(r, c) && rnd() > 0.52) cells.push([r, c])
  const F = ({ r, c }: { r: number; c: number }) => (
    <g>
      <rect x={c} y={r} width="7" height="7" rx="1.6" fill="#111" />
      <rect x={c + 1} y={r + 1} width="5" height="5" rx="1.1" fill="#fff" />
      <rect x={c + 2} y={r + 2} width="3" height="3" rx="0.8" fill="#111" />
    </g>
  )
  return (
    <svg viewBox={`-1 -1 ${n + 2} ${n + 2}`} width={size} height={size} className="rounded-[14px] bg-white" role="img" aria-label="Demo QR code">
      {cells.map(([r, c]) => (
        <rect key={`${r}-${c}`} x={c + 0.06} y={r + 0.06} width="0.88" height="0.88" rx="0.2" fill="#111" />
      ))}
      <F r={0} c={0} />
      <F r={0} c={n - 7} />
      <F r={n - 7} c={0} />
      <rect x={n / 2 - 2.5} y={n / 2 - 2.5} width="5" height="5" rx="1.4" fill="#fff" />
      <rect x={n / 2 - 1.8} y={n / 2 - 1.8} width="3.6" height="3.6" rx="1" fill="#246B50" />
    </svg>
  )
}

function Upi() {
  const { s, set, nav } = useApp()
  const total = grandTotal(s)
  const hasUpi = !!s.store.upiId
  return (
    <Screen
      header={<TopBar title="UPI payment" sub={`Bill ${nextNo(s)}`} onBack={nav.pop} />}
      footer={
        <div className="space-y-2">
          <Btn size="lg" full icon={CircleCheck} onClick={() => nav.dialog('paymentConfirm', { method: 'upi' })}>
            I received this payment
          </Btn>
          <Btn variant="text" full onClick={nav.pop}>
            Cancel and go back
          </Btn>
        </div>
      }
    >
      <div className="space-y-4 px-4 pt-4">
        <div className="rounded-[28px] bg-blue px-5 py-5 text-center">
          <p className="text-[13px] font-semibold text-ink-2">Amount payable</p>
          <p className="tnum mt-1 text-[40px] leading-none font-bold tracking-[-0.03em]">{inr(total, true)}</p>
          {s.customer.name && <p className="mt-2 text-[13px] text-ink-2">from {s.customer.name}</p>}
        </div>

        {!s.qrVisible ? (
          <div className="anim-fade rounded-[28px] bg-surface p-5 text-center shadow-e1">
            <span className="mx-auto grid h-14 w-14 place-items-center rounded-full bg-surface-2">
              <QrCode size={26} />
            </span>
            <p className="mt-3 text-[15px] font-bold">Customer can scan your shop's QR</p>
            <p className="mt-1 text-[13px] leading-relaxed text-ink-2">Use your own printed or physical UPI QR. Confirm only after the payment shows in your UPI app or soundbox.</p>
            {hasUpi ? (
              <Btn variant="tonal" icon={Eye} className="mt-4" onClick={() => set((x) => ({ ...x, qrVisible: true }))}>
                Show QR with amount
              </Btn>
            ) : (
              <div className="mt-4">
                <Note tone="amber">Add your UPI ID in Settings → Payments to show a QR with the exact amount.</Note>
              </div>
            )}
          </div>
        ) : (
          <div className="anim-pop rounded-[28px] bg-white p-5 text-center text-[#202420] shadow-e2">
            <div className="flex items-center justify-center gap-2">
              <StoreLogo v={s.store.logo} size={28} />
              <span className="text-[15px] font-bold">{s.store.name}</span>
            </div>
            <div className="relative mx-auto mt-4 w-fit">
              <DemoQR size={210} />
              <span className="absolute -top-2 -right-3 rotate-6 rounded-full bg-[#FFDAD6] px-2.5 py-1 text-[10px] font-extrabold tracking-wider text-[#8C1D18]">DEMO QR</span>
            </div>
            <p className="tnum mt-3 text-[22px] font-bold">{inr(total, true)}</p>
            <p className="text-[13px] text-[#555d54]">{s.store.upiId}</p>
            <button type="button" onClick={() => set((x) => ({ ...x, qrVisible: false }))} className="mx-auto mt-3 flex h-10 items-center gap-1.5 rounded-full bg-[#EFF2EC] px-4 text-[13px] font-bold">
              <EyeOff size={15} /> Hide QR
            </button>
          </div>
        )}
        <Note icon={ShieldAlert} tone="amber">
          This app does not check your bank. Approve only after you see the money arrive.
        </Note>
      </div>
    </Screen>
  )
}

function PaymentConfirm({ p }: { p: { method: 'upi' | 'cash' } }) {
  const { s, nav, act } = useApp()
  const [ref, setRef] = useState('')
  return (
    <Dialog
      icon={CircleCheck}
      tone="primary"
      title="Confirm UPI payment?"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Not yet
          </Btn>
          <Btn onClick={() => act.complete(p?.method ?? 'upi', 'paid', ref || undefined, true)}>Yes, I received it</Btn>
        </>
      }
    >
      <p>
        You confirm that you received <b className="tnum text-ink">{inr(grandTotal(s), true)}</b> by UPI. The app does not check a bank. This bill is marked <b className="text-ink">manually confirmed</b>.
      </p>
      <div className="mt-4 text-left">
        <Field label="UPI reference" optional value={ref} onChange={setRef} placeholder="Last 4–12 digits" inputMode="numeric" />
      </div>
    </Dialog>
  )
}

export function SuccessMark({ tone = 'paid' }: { tone?: 'paid' | 'unpaid' }) {
  if (tone === 'unpaid')
    return (
      <span className="anim-pop mx-auto grid h-24 w-24 place-items-center rounded-full bg-warn-soft text-warn">
        <Clock size={44} strokeWidth={2.2} />
      </span>
    )
  return (
    <span className="anim-pop relative mx-auto grid h-24 w-24 place-items-center rounded-full bg-primary-soft">
      <span className="absolute inset-0 animate-ping rounded-full bg-primary-soft opacity-40 [animation-iteration-count:1]" />
      <svg viewBox="0 0 48 48" width="56" height="56" className="relative">
        <circle cx="24" cy="24" r="20" fill="var(--app-primary)" />
        <path d="M15 24.5l6 6 12-13" fill="none" stroke="var(--app-on-primary)" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" strokeDasharray="60" style={{ animation: 'draw 500ms 150ms ease-out both' }} />
      </svg>
    </span>
  )
}

const METHOD_LABEL: Record<string, string> = { cash: 'Cash', upi: 'UPI', credit: 'Credit', custom: 'Custom' }
const methodLabel = (b: Bill) => (b.method === 'custom' ? b.methodName || 'Custom payment' : METHOD_LABEL[b.method] ?? 'Other')

function Complete({ p }: { p?: { no?: string } }) {
  const { s, nav, act } = useApp()
  const b = s.bills.find((x) => x.no === p?.no) ?? s.bills[0]
  const paid = b.status === 'paid'
  const wa = b.phone
  const actions = [
    { i: ReceiptText, l: 'View Bill', on: () => nav.push('receipt', { no: b.no }) },
    { i: MessageCircle, l: 'WhatsApp', on: () => nav.sheet('share', { no: b.no, mode: 'whatsapp' }) },
    { i: Share2, l: 'Share', on: () => nav.sheet('share', { no: b.no, mode: 'android' }) },
    { i: Download, l: 'Save PDF', on: () => nav.toast(`Saved to Downloads/${s.store.name.replace(/\s/g, '')}/${b.no}.pdf`) },
    { i: Printer, l: 'Print', on: () => (s.printer.connected ? nav.toast(`Printing on ${s.printer.name}…`) : nav.dialog('printerOff')) },
  ]
  return (
    <div className="absolute inset-0 flex flex-col bg-bg px-4 pt-16 pb-9">
      <div className="text-center">
        <SuccessMark tone={paid ? 'paid' : 'unpaid'} />
        <h1 className="mt-5 text-[22px] font-bold tracking-[-0.02em]">{paid ? 'Payment received' : 'Saved as unpaid'}</h1>
        <p className="tnum mt-1 text-[40px] leading-none font-bold tracking-[-0.03em]">{inr(b.total, true)}</p>
        <div className="mt-3 flex items-center justify-center gap-1.5">
          <Chip>{b.no}</Chip>
          <Chip tone="blue">{methodLabel(b)}</Chip>
          <Chip tone={paid ? 'green' : 'amber'}>{paid ? 'Paid' : 'Unpaid'}</Chip>
        </div>
        {!paid && <p className="mt-3 text-[13px] text-ink-2">{b.customer ? `${inr(b.total)} due from ${b.customer}` : 'Added to outstanding credit'}</p>}
      </div>
      {wa && (
        <button type="button" onClick={() => nav.sheet('share', { no: b.no, mode: 'whatsapp' })} className="press mt-7 flex items-center gap-3 rounded-[24px] bg-[#DCF8C6] p-3 text-left text-[#0b3d1f] dark:bg-[#1f3a28] dark:text-[#d6f5dd]">
          <span className="grid h-11 w-11 place-items-center rounded-full bg-[#25D366] text-white">
            <MessageCircle size={21} />
          </span>
          <span className="flex-1">
            <span className="block text-[14px] font-bold">Send receipt to {b.customer?.split(' ')[0] ?? 'customer'}</span>
            <span className="block text-[12px] opacity-75">Opens WhatsApp chat · +91 {wa}</span>
          </span>
          <ArrowRight size={18} />
        </button>
      )}
      <div className={cx('grid grid-cols-5 gap-1', wa ? 'mt-4' : 'mt-8')}>
        {actions.map(({ i: I, l, on }) => (
          <button key={l} type="button" onClick={on} className="press flex flex-col items-center gap-1.5 rounded-[20px] py-2 text-[11.5px] font-semibold text-ink-2">
            <span className="grid h-12 w-12 place-items-center rounded-full bg-surface text-ink shadow-e1">
              <I size={20} />
            </span>
            {l}
          </button>
        ))}
      </div>
      <div className="mt-auto">
        <Btn size="lg" full icon={Plus} onClick={act.newBill}>
          Start New Bill
        </Btn>
      </div>
    </div>
  )
}

export const textReceipt = (s: AppState, b: Bill) =>
  [
    `*${s.store.name}*`,
    `Bill ${b.no} · ${b.date}, ${b.time}`,
    '',
    ...b.items.map((l) => `${l.name} ${fmtQty(l.qty, l.unit, l.customUnit).replace('× ', 'x')} – ${inr(lineTotal(l))}`),
    b.discount ? `Discount – ${inr(b.discount)}` : '',
    `*Total: ${inr(b.total, true)}*`,
    `${methodLabel(b)} · ${b.status === 'paid' ? 'Paid' : 'Unpaid'}`,
    '',
    s.thanks,
  ]
    .filter((x, i, a) => x !== '' || a[i - 1] !== '')
    .join('\n')

function ShareSheet({ p }: { p: { no?: string; mode: 'whatsapp' | 'android' } }) {
  const { s, nav } = useApp()
  const b = s.bills.find((x) => x.no === p.no) ?? s.bills[0]
  const [fmt, setFmt] = useState<'image' | 'pdf' | 'text'>('pdf')
  if (p.mode === 'whatsapp')
    return (
      <Sheet title="Send on WhatsApp" sub={b.phone ? `To ${b.customer ?? 'customer'} · +91 ${b.phone}` : 'Choose a chat in WhatsApp'}>
        <div className="rounded-[22px] bg-[#E7DED3] p-3 dark:bg-[#1b2420]">
          <div className="ml-auto max-w-[88%] rounded-[16px] rounded-tr-[4px] bg-[#D9FDD3] px-3 py-2 text-[12.5px] leading-snug whitespace-pre-line text-[#111b21] shadow-e1 dark:bg-[#005c4b] dark:text-[#e9edef]">
            {textReceipt(s, b)}
          </div>
        </div>
        <p className="mt-3 text-[12px] text-ink-3">WhatsApp opens with this message filled in. You tap send there; nothing is sent automatically.</p>
        <div className="mt-4 space-y-2">
          <Btn size="lg" full icon={MessageCircle} className="!bg-[#25D366] !text-[#05290f]" onClick={() => (nav.closeSheet(), nav.toast('Opening WhatsApp…'))}>
            {b.phone ? 'Open chat with message' : 'Open WhatsApp'}
          </Btn>
          <Btn variant="outline" full icon={FileText} onClick={() => nav.sheet('share', { no: b.no, mode: 'android' })}>
            Send as PDF instead
          </Btn>
        </div>
      </Sheet>
    )
  const apps = [
    { l: 'WhatsApp', c: '#25D366', i: MessageCircle },
    { l: 'Messages', c: '#4F7FE0', i: MessageSquare },
    { l: 'Gmail', c: '#EA4335', i: Mail },
    { l: 'Drive', c: '#1FA463', i: Download },
    { l: 'Bluetooth', c: '#2D7FF9', i: Bluetooth },
  ]
  return (
    <Sheet title="Share bill" sub={`${b.no} · ${inr(b.total)}`}>
      <div className="mb-4 grid grid-cols-3 gap-2">
        {([
          ['pdf', 'PDF', FileText],
          ['image', 'Image', ImageIcon],
          ['text', 'Text', ReceiptText],
        ] as const).map(([k, l, I]) => (
          <button key={k} type="button" onClick={() => setFmt(k)} className={cx('press flex h-16 flex-col items-center justify-center gap-1 rounded-[20px] text-[13px] font-semibold', fmt === k ? 'bg-primary-soft text-on-primary-soft ring-2 ring-primary' : 'bg-surface shadow-e1')}>
            <I size={20} />
            {l}
          </button>
        ))}
      </div>
      <div className="rounded-[24px] bg-surface p-4 shadow-e1">
        <p className="mb-3 text-[12px] font-semibold text-ink-3">Android share menu</p>
        <div className="grid grid-cols-5 gap-1">
          {apps.map(({ l, c, i: I }) => (
            <button key={l} type="button" onClick={() => (nav.closeSheet(), nav.toast(`Shared ${fmt.toUpperCase()} via ${l}`))} className="flex flex-col items-center gap-1.5 text-[11px] font-medium text-ink-2">
              <span className="grid h-12 w-12 place-items-center rounded-full text-white" style={{ background: c }}>
                <I size={20} />
              </span>
              {l}
            </button>
          ))}
        </div>
      </div>
      <Btn variant="outline" full icon={Copy} className="mt-3" onClick={() => (nav.closeSheet(), nav.toast('Receipt text copied'))}>
        Copy receipt text
      </Btn>
    </Sheet>
  )
}

/* ---------------- receipts ---------------- */
export function Receipt({ s, b, format }: { s: AppState; b: Bill; format: 'digital' | 'pdf' | '58' | '80' }) {
  const st = s.store
  const sub = cartSubtotal(b.items)
  const taxes = taxPartsFor(s, sub - b.discount)
  const taxId = taxIdText(s)
  const statusMap: Record<string, string> = { paid: 'PAID', unpaid: 'UNPAID', partial: 'PARTIALLY PAID', pending: 'PENDING', cancelled: 'CANCELLED', refunded: 'REFUNDED', failed: 'FAILED' }
  const statusLabel = statusMap[b.status] ?? 'UNPAID'
  if (format === '58' || format === '80') {
    const w = format === '58' ? 232 : 316
    const hr = <div className="my-1.5 border-t border-dashed border-black/60" />
    return (
      <div className="mx-auto bg-white px-3 py-4 font-mono text-[11px] leading-[1.45] text-black shadow-e2" style={{ width: w }}>
        <div className="text-center">
          {s.showLogo && st.logo && <div className="mb-1 flex justify-center grayscale"><StoreLogo v={st.logo} size={32} /></div>}
          <div className="text-[13px] font-bold uppercase">{st.name}</div>
          {st.address && <div>{st.address}</div>}
          {st.phone && <div>Ph: {st.phone}</div>}
          {taxId && <div>{taxId}</div>}
        </div>
        {hr}
        <div className="flex justify-between">
          <span>Bill: {b.no}</span>
          <span>{b.time}</span>
        </div>
        <div>Date: {b.date === 'Today' ? '9 Dec 2025' : b.date === 'Yesterday' ? '8 Dec 2025' : b.date}</div>
        {b.customer && <div>Customer: {b.customer}</div>}
        {hr}
        {format === '80' && (
          <div className="flex font-bold">
            <span className="flex-1">Item</span>
            <span className="w-14 text-right">Qty</span>
            <span className="w-14 text-right">Rate</span>
            <span className="w-16 text-right">Amt</span>
          </div>
        )}
        {b.items.map((l) => (
          <div key={l.id}>
            {format === '58' ? (
              <>
                <div>{l.name}</div>
                <div className="flex justify-between pl-2">
                  <span>
                    {fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')} x {l.rate}
                    {l.custom !== null ? '*' : ''}
                  </span>
                  <span>{lineTotal(l).toFixed(2)}</span>
                </div>
              </>
            ) : (
              <div className="flex">
                <span className="min-w-0 flex-1 truncate">{l.name}</span>
                <span className="w-14 text-right">{fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')}</span>
                <span className="w-14 text-right">{l.rate}</span>
                <span className="w-16 text-right">{lineTotal(l).toFixed(2)}</span>
              </div>
            )}
          </div>
        ))}
        {hr}
        <div className="flex justify-between">
          <span>Subtotal</span>
          <span>{sub.toFixed(2)}</span>
        </div>
        {b.discount > 0 && (
          <div className="flex justify-between">
            <span>Discount</span>
            <span>-{b.discount.toFixed(2)}</span>
          </div>
        )}
        {taxes.map((t) => (
          <div key={t.key} className="flex justify-between">
            <span>{t.name} {t.rate}%</span>
            <span>{t.amount.toFixed(2)}</span>
          </div>
        ))}
        <div className="mt-1 flex justify-between text-[14px] font-bold">
          <span>TOTAL</span>
          <span>Rs.{b.total.toFixed(2)}</span>
        </div>
        {hr}
        <div className="flex justify-between">
          <span>{methodLabel(b)}</span>
          <span className="font-bold">{statusLabel}</span>
        </div>
        {b.ref && <div>Ref: {b.ref}</div>}
        {b.items.some((l) => l.custom !== null) && <div className="text-[10px]">* custom price</div>}
        {hr}
        <div className="text-center">{s.thanks}</div>
      </div>
    )
  }
  if (format === 'pdf')
    return (
      <div className="mx-auto w-full bg-white p-5 text-[10.5px] text-[#202420] shadow-e2" style={{ aspectRatio: '1 / 1.414' }}>
        <div className="flex items-start justify-between border-b-2 border-[#202420] pb-3">
          <div className="flex gap-2.5">
            {s.showLogo && <StoreLogo v={st.logo} size={36} />}
            <div>
              <div className="text-[15px] font-bold">{st.name}</div>
              {st.address && <div className="max-w-[180px] text-[#555d54]">{st.address}</div>}
              {st.phone && <div className="text-[#555d54]">{st.phone}</div>}
            </div>
          </div>
          <div className="text-right">
            <div className="text-[13px] font-bold tracking-wider">{hasTax(s) ? 'TAX INVOICE' : 'BILL'}</div>
            <div>{b.no}</div>
            <div className="text-[#555d54]">
              {b.date}, {b.time}
            </div>
            {taxId && <div className="text-[#555d54]">{taxId}</div>}
          </div>
        </div>
        {b.customer && (
          <div className="mt-2.5 text-[#555d54]">
            Billed to <b className="text-[#202420]">{b.customer}</b>
            {b.phone && ` · ${b.phone}`}
          </div>
        )}
        <table className="tnum mt-3 w-full">
          <thead>
            <tr className="border-b border-[#202420] text-left">
              <th className="py-1 font-semibold">#</th>
              <th className="py-1 font-semibold">Item</th>
              <th className="py-1 text-right font-semibold">Qty</th>
              <th className="py-1 text-right font-semibold">Rate</th>
              <th className="py-1 text-right font-semibold">Amount</th>
            </tr>
          </thead>
          <tbody>
            {b.items.map((l, i) => (
              <tr key={l.id} className="border-b border-[#dce1d7]">
                <td className="py-1">{i + 1}</td>
                <td className="py-1">
                  {l.name}
                  {l.custom !== null && <span className="text-[#7d857b]"> (custom)</span>}
                </td>
                <td className="py-1 text-right">{fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')}</td>
                <td className="py-1 text-right">{inr(l.rate)}</td>
                <td className="py-1 text-right">{inr(lineTotal(l), true)}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <div className="tnum mt-3 ml-auto w-[55%] space-y-0.5">
          <div className="flex justify-between"><span>Subtotal</span><span>{inr(sub, true)}</span></div>
          {b.discount > 0 && <div className="flex justify-between"><span>Discount</span><span>− {inr(b.discount, true)}</span></div>}
          {taxes.map((t) => <div key={t.key} className="flex justify-between"><span>{t.name} {t.rate}%</span><span>{inr(t.amount, true)}</span></div>)}
          <div className="flex justify-between border-t-2 border-[#202420] pt-1 text-[13px] font-bold"><span>Total</span><span>{inr(b.total, true)}</span></div>
          <div className="flex justify-between text-[#555d54]"><span>{methodLabel(b)}</span><span className="font-bold">{statusLabel}</span></div>
          {b.ref && <div className="text-right text-[#555d54]">Ref {b.ref}</div>}
        </div>
        <div className="mt-6 text-center text-[#555d54]">{s.thanks}</div>
      </div>
    )
  return (
    <div className="mx-auto w-full overflow-hidden rounded-[28px] bg-white text-[#202420] shadow-e2">
      <div className="bg-[#E0EDC9] px-5 pt-5 pb-4 text-center">
        {s.showLogo && <div className="mb-2 flex justify-center"><StoreLogo v={st.logo} size={40} /></div>}
        <div className="text-[17px] font-bold">{st.name}</div>
        {st.address && <div className="mt-0.5 text-[11.5px] text-[#555d54]">{st.address}</div>}
        <div className="text-[11.5px] text-[#555d54]">{[st.phone, taxId].filter(Boolean).join(' · ')}</div>
      </div>
      <div className="tnum px-5 py-4 text-[13px]">
        <div className="flex justify-between text-[12px] text-[#7d857b]">
          <span>{b.no}</span>
          <span>{b.date}, {b.time}</span>
        </div>
        {b.customer && <div className="mt-1 text-[12px] text-[#555d54]">Customer: <b className="text-[#202420]">{b.customer}</b></div>}
        <div className="mt-3 space-y-2 border-y border-dashed border-[#dce1d7] py-3">
          {b.items.map((l) => (
            <div key={l.id} className="flex gap-2">
              <div className="min-w-0 flex-1">
                <div className="truncate font-semibold">{l.name}</div>
                <div className="text-[11.5px] text-[#7d857b]">
                  {fmtQty(l.qty, l.unit, l.customUnit).replace('× ', '')} × {inr(l.rate)}{unitSuffix(l.unit, l.customUnit)}
                  {l.custom !== null && ' · custom price'}
                </div>
              </div>
              <div className="font-semibold">{inr(lineTotal(l), true)}</div>
            </div>
          ))}
        </div>
        <div className="mt-3 space-y-1">
          <div className="flex justify-between text-[#555d54]"><span>Subtotal</span><span>{inr(sub, true)}</span></div>
          {b.discount > 0 && <div className="flex justify-between text-[#555d54]"><span>Discount</span><span>− {inr(b.discount, true)}</span></div>}
          {taxes.map((t) => <div key={t.key} className="flex justify-between text-[#555d54]"><span>{t.name} {t.rate}%</span><span>{inr(t.amount, true)}</span></div>)}
          <div className="flex justify-between pt-1 text-[18px] font-bold"><span>Total</span><span>{inr(b.total, true)}</span></div>
        </div>
        <div className="mt-3 flex items-center justify-between rounded-[14px] bg-[#F7F8F5] px-3 py-2 text-[12px]">
          <span>{methodLabel(b)}{b.ref && ` · Ref ${b.ref}`}</span>
          <span className={cx('rounded-full px-2 py-0.5 font-bold', b.status === 'paid' ? 'bg-[#D4EAD9] text-[#0d3b29]' : b.status === 'partial' ? 'bg-[#D6E8FF] text-[#2a5ea8]' : b.status === 'unpaid' ? 'bg-[#FFEFC8] text-[#8a5a00]' : 'bg-[#FFDAD6] text-[#8C1D18]')}>{statusLabel}</span>
        </div>
        <p className="mt-4 text-center text-[12.5px] text-[#555d54]">{s.thanks}</p>
      </div>
    </div>
  )
}

function ReceiptScreen({ p }: { p?: { no?: string; format?: 'digital' | 'pdf' | '58' | '80' } }) {
  const { s, nav } = useApp()
  const b = s.bills.find((x) => x.no === p?.no) ?? s.bills[0]
  const [fmt, setFmt] = useState(p?.format ?? 'digital')
  return (
    <Screen
      header={<TopBar title="Receipt" sub={`${b.no} · ${b.date}`} onBack={nav.pop} />}
      footer={
        <div className="grid grid-cols-3 gap-2">
          <Btn variant="outline" icon={Printer} onClick={() => (s.printer.connected ? nav.toast(`Printing on ${s.printer.name}…`) : nav.dialog('printerOff'))}>
            Print
          </Btn>
          <Btn variant="outline" icon={Download} onClick={() => nav.toast(`Saved ${b.no}.pdf to Downloads`)}>
            PDF
          </Btn>
          <Btn icon={Share2} onClick={() => nav.sheet('share', { no: b.no, mode: 'android' })}>
            Share
          </Btn>
        </div>
      }
    >
      <div className="no-scrollbar flex gap-2 overflow-x-auto px-3 pt-3 pb-3">
        {([
          ['digital', 'Digital'],
          ['pdf', 'PDF'],
          ['58', '58 mm'],
          ['80', '80 mm'],
        ] as const).map(([k, l]) => (
          <Choice key={k} active={fmt === k} onClick={() => setFmt(k)}>
            {l}
          </Choice>
        ))}
      </div>
      <div className="px-4 pb-4">
        <div className={cx('rounded-[28px] p-3', fmt === '58' || fmt === '80' ? 'bg-surface-3' : '')}>
          <Receipt s={s} b={b} format={fmt} />
        </div>
      </div>
    </Screen>
  )
}

function PrinterOff() {
  const { nav } = useApp()
  return (
    <Dialog
      icon={Printer}
      tone="warn"
      title="Printer not connected"
      actions={
        <>
          <Btn variant="text" onClick={nav.closeDialog}>
            Later
          </Btn>
          <Btn onClick={() => nav.openSettings('set-printer')}>Connect printer</Btn>
        </>
      }
    >
      Turn on your Bluetooth printer and keep it near the phone. The bill is saved; you can print it from History anytime.
    </Dialog>
  )
}

export const screens = { cart: Cart, checkout: Checkout, upi: Upi, complete: Complete, receipt: ReceiptScreen }
export const sheets = { customer: CustomerSheet, discount: DiscountSheet, share: ShareSheet }
export const dialogs = { paymentConfirm: PaymentConfirm, printerOff: PrinterOff }
