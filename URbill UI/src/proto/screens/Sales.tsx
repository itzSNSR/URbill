import { useState } from 'react'
import { ArrowDownRight, ArrowUpRight, CalendarDays, ChartColumn, ChevronLeft, ChevronRight, Download } from 'lucide-react'
import { BEST_CATS, BEST_PRODUCTS, DAILY, HOURLY, MONTHLY, SAMPLE_PRODUCTS, inr, type ColorKey } from '../data'
import { useApp } from '../state'
import { Btn, Card, Choice, EmptyState, IconBtn, ProductVisual, Sheet, TopBar, cx, pillBg, STATUS_H } from '../ui'

type Range = 'day' | 'yesterday' | 'week' | 'month' | 'year' | 'custom'
const STATS: Record<Range, { label: string; total: number; bills: number; collected: number; credit: number; profit: number; prev: number; prevLabel: string; discounts: number; refunds: number }> = {
  day: { label: 'Today', total: 9415, bills: 38, collected: 8104, credit: 1311, profit: 1942, prev: 8240, prevLabel: 'yesterday', discounts: 240, refunds: 0 },
  yesterday: { label: 'Yesterday', total: 8240, bills: 34, collected: 7310, credit: 930, profit: 1710, prev: 7980, prevLabel: 'the day before', discounts: 180, refunds: 120 },
  week: { label: 'This week', total: 67890, bills: 271, collected: 61230, credit: 6660, profit: 13120, prev: 63410, prevLabel: 'last week', discounts: 1250, refunds: 480 },
  month: { label: 'This month', total: 84650, bills: 342, collected: 76120, credit: 8530, profit: 16480, prev: 75310, prevLabel: 'last month', discounts: 3100, refunds: 940 },
  year: { label: 'This year', total: 2390850, bills: 9614, collected: 2312400, credit: 78450, profit: 461200, prev: 2108400, prevLabel: 'last year', discounts: 48200, refunds: 12400 },
  custom: { label: '1 – 15 Nov 2025', total: 121480, bills: 498, collected: 113900, credit: 7580, profit: 23460, prev: 109720, prevLabel: 'the previous period', discounts: 1820, refunds: 0 },
}
const compact = (n: number) => (n >= 100000 ? `₹${(n / 100000).toFixed(n >= 1000000 ? 1 : 2)}L` : n >= 1000 ? `₹${(n / 1000).toFixed(1)}k` : `₹${n}`)

export function BarChart({ data, highlight, height = 150 }: { data: { l: string; v: number }[]; highlight?: number; height?: number }) {
  const max = Math.max(...data.map((d) => d.v))
  const [sel, setSel] = useState<number | null>(highlight ?? null)
  return (
    <div>
      <div className="tnum mb-2 h-5 text-[12px] font-semibold text-ink-2">{sel !== null && `${data[sel].l}: ${inr(data[sel].v)}`}</div>
      <div className="flex items-end gap-1.5" style={{ height }}>
        {data.map((d, i) => (
          <button key={d.l + i} type="button" onClick={() => setSel(i)} className="flex h-full flex-1 flex-col items-center justify-end gap-1.5" aria-label={`${d.l} ${inr(d.v)}`}>
            <span className={cx('w-full rounded-full transition-all duration-500', i === sel ? 'bg-primary' : 'bg-primary-soft')} style={{ height: `${Math.max(6, (d.v / max) * 100)}%` }} />
            <span className={cx('text-[10px] font-semibold', i === sel ? 'text-ink' : 'text-ink-3')}>{d.l}</span>
          </button>
        ))}
      </div>
    </div>
  )
}

export function TrendChart({ data, height = 120 }: { data: number[]; height?: number }) {
  const w = 320
  const max = Math.max(...data) * 1.1
  const min = Math.min(...data) * 0.8
  const pts = data.map((v, i) => [(i / (data.length - 1)) * w, height - ((v - min) / (max - min)) * height])
  const line = pts.map((p, i) => `${i ? 'L' : 'M'}${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(' ')
  const last = pts[pts.length - 1]
  return (
    <svg viewBox={`0 0 ${w} ${height + 4}`} className="w-full overflow-visible" role="img" aria-label="Daily sales trend">
      {[0.25, 0.5, 0.75].map((g) => (
        <line key={g} x1="0" x2={w} y1={height * g} y2={height * g} stroke="var(--app-line)" strokeDasharray="3 4" />
      ))}
      <path d={`${line} L${w},${height} L0,${height} Z`} fill="var(--app-primary)" opacity="0.12" />
      <path d={line} fill="none" stroke="var(--app-primary)" strokeWidth="2.5" strokeLinejoin="round" strokeLinecap="round" />
      <circle cx={last[0]} cy={last[1]} r="5" fill="var(--app-surface)" stroke="var(--app-primary)" strokeWidth="2.5" />
    </svg>
  )
}

export function PaymentSplit({ parts }: { parts: { l: string; v: number; c: string }[] }) {
  const total = parts.reduce((a, p) => a + p.v, 0)
  return (
    <div>
      <div className="flex h-4 gap-1 overflow-hidden rounded-full">
        {parts.map((p) => (
          <span key={p.l} className="h-full rounded-full" style={{ width: `${(p.v / total) * 100}%`, background: p.c }} />
        ))}
      </div>
      <div className="mt-3 grid grid-cols-3 gap-2">
        {parts.map((p) => (
          <div key={p.l}>
            <span className="flex items-center gap-1.5 text-[12px] font-semibold text-ink-2">
              <span className="h-2.5 w-2.5 rounded-full" style={{ background: p.c }} />
              {p.l} · {Math.round((p.v / total) * 100)}%
            </span>
            <span className="tnum text-[14px] font-bold">{inr(p.v)}</span>
          </div>
        ))}
      </div>
    </div>
  )
}

/** Statistics is a bottom-nav tab in both barcode modes. The legacy detail route remains available for compatibility. */
function SalesView({ onBack }: { onBack?: () => void }) {
  const { s, set, nav } = useApp()
  const r = s.salesRange
  const st = STATS[r]
  const delta = ((st.total - st.prev) / st.prev) * 100
  const up = delta >= 0
  if (!s.bills.length)
    return (
      <div className="absolute inset-0 flex flex-col bg-bg" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar title="Statistics" sub="No sales yet" onBack={onBack} />
        <div className="px-4 pt-6">
          <EmptyState icon={ChartColumn} tone={3} title="Your sales will show here" body="After your first bill you'll see today's total, trends, best sellers and payment split." action={<Btn onClick={() => nav.tab('billing')}>Create first bill</Btn>} />
          <div className="mt-2 flex h-24 items-end gap-2 rounded-[24px] bg-surface p-4 opacity-60 shadow-e1">
            {[30, 50, 40, 70, 55, 80, 45].map((h, i) => (
              <span key={i} className="flex-1 rounded-full bg-surface-3" style={{ height: `${h}%` }} />
            ))}
          </div>
        </div>
      </div>
    )
  const chart =
    r === 'day' || r === 'yesterday'
      ? HOURLY.map((h) => ({ l: h.h, v: h.v }))
      : r === 'week'
        ? ['Wed', 'Thu', 'Fri', 'Sat', 'Sun', 'Mon', 'Tue'].map((l, i) => ({ l, v: DAILY[23 + i] }))
        : r === 'custom'
          ? DAILY.slice(0, 15).map((v, i) => ({ l: String(i + 1), v }))
          : MONTHLY.map((m) => ({ l: m.m.slice(0, 1), v: m.v }))
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 space-y-2.5 pb-2" style={{ paddingTop: STATUS_H + 6 }}>
        <TopBar title="Statistics" sub={st.label} onBack={onBack} actions={<IconBtn icon={Download} label="Export report" size={44} onClick={() => nav.toast('Sales report saved as CSV (prototype)')} />} />
        <div className="no-scrollbar flex gap-2 overflow-x-auto px-3">
          {(['day', 'yesterday', 'week', 'month'] as const).map((k) => (
            <Choice key={k} active={r === k} onClick={() => set((x) => ({ ...x, salesRange: k }))}>
              {{ day: 'Today', yesterday: 'Yesterday', week: 'This Week', month: 'This Month' }[k]}
            </Choice>
          ))}
          <Choice active={r === 'custom'} onClick={() => nav.sheet('dateRange')}>
            <CalendarDays size={15} /> Custom Range
          </Choice>
        </div>
      </div>
      <div className="no-scrollbar min-h-0 flex-1 space-y-3 overflow-y-auto px-3 pt-1" style={{ paddingBottom: s.barcode.enabled ? 132 : 110 }}>
        {s.sampleMode && (
          <div className="rounded-[18px] bg-warn-soft px-3.5 py-2.5 text-[11.5px] font-medium text-warn">
            Demonstration data · sample bills are included. Start real billing to see only your shop's figures.
          </div>
        )}
        <div className="rounded-[28px] bg-primary p-5 text-on-primary">
          <p className="text-[13px] font-medium opacity-85">{r === 'day' ? "Today's net sales" : `Net sales · ${st.label}`}</p>
          <p className="tnum mt-1 text-[34px] leading-none font-semibold tracking-[-0.03em]">{inr(st.total)}</p>
          <span className="mt-3 inline-flex items-center gap-1 rounded-full bg-on-primary/15 px-2.5 py-1 text-[12px] font-semibold">
            {up ? <ArrowUpRight size={14} /> : <ArrowDownRight size={14} />}
            {up ? '+' : ''}
            {delta.toFixed(1)}% vs {st.prevLabel}
          </span>
        </div>
        <div className="grid grid-cols-2 gap-2">
          {[
            { l: 'Gross sales', v: inr(st.total + st.discounts), bg: 'var(--p-mint)' },
            { l: 'Net sales', v: inr(st.total), bg: 'var(--p-blue)' },
            { l: 'Discounts', v: inr(st.discounts), bg: 'var(--p-yellow)' },
            { l: 'Amount collected', v: inr(st.collected), bg: 'var(--p-lavender)' },
            { l: 'Outstanding credit', v: inr(st.credit), bg: 'var(--p-peach)' },
            { l: 'Refunds', v: inr(st.refunds), bg: 'var(--p-coral)' },
            { l: 'Number of bills', v: st.bills.toLocaleString('en-IN'), bg: 'var(--p-pink)' },
            { l: 'Average bill', v: inr(Math.round(st.total / st.bills)), bg: 'var(--p-neutral)' },
          ].map((k) => (
            <div key={k.l} className="rounded-[22px] px-4 py-3" style={{ background: k.bg }}>
              <p className="text-[11.5px] font-medium text-ink-2">{k.l}</p>
              <p className="tnum text-[17px] font-semibold">{k.v}</p>
            </div>
          ))}
        </div>
        {s.products.some((p) => p.cost) && (
          <div className="flex items-center justify-between rounded-[22px] bg-surface px-4 py-3 shadow-e1">
            <div>
              <p className="text-[12px] font-medium text-ink-2">Estimated profit</p>
              <p className="text-[11px] text-ink-3">Cost price is known for some items</p>
            </div>
            <p className="tnum text-[18px] font-semibold text-primary">{inr(st.profit)}</p>
          </div>
        )}
        {r !== 'day' && (
          <div className="grid grid-cols-3 gap-2">
            {[
              ['Today', 9415],
              ['This month', 84650],
              ['This year', 2390850],
            ].map(([l, v]) => (
              <div key={l} className="rounded-[20px] bg-surface px-3 py-2.5 shadow-e1">
                <p className="text-[11px] font-semibold text-ink-3">{l}</p>
                <p className="tnum text-[14px] font-bold">{compact(v as number)}</p>
              </div>
            ))}
          </div>
        )}
        <Card>
          <div className="flex items-center justify-between">
            <h3 className="text-[15px] font-bold">{r === 'day' ? 'Sales by hour' : r === 'year' || r === 'month' ? 'Monthly sales · 2025' : 'Sales by day'}</h3>
            <span className="text-[12px] text-ink-3">Tap a bar</span>
          </div>
          <BarChart data={chart} highlight={chart.length - 1 - (r === 'month' || r === 'year' ? 0 : 0)} />
        </Card>
        <Card>
          <div className="mb-3 flex items-center justify-between">
            <h3 className="text-[15px] font-bold">Daily trend · last 30 days</h3>
            <span className="tnum text-[12px] font-semibold text-primary">{inr(DAILY[DAILY.length - 1])} today</span>
          </div>
          <TrendChart data={DAILY} />
        </Card>
        <Card>
          <h3 className="mb-3 text-[15px] font-bold">Payment methods</h3>
          <PaymentSplit
            parts={[
              { l: 'Cash', v: Math.round(st.collected * 0.52), c: 'var(--app-primary)' },
              { l: 'UPI', v: Math.round(st.collected * 0.48), c: 'var(--app-info)' },
              { l: 'Credit', v: st.credit, c: 'var(--app-warn)' },
            ]}
          />
        </Card>
        <Card>
          <h3 className="mb-2 text-[15px] font-bold">Best-selling products</h3>
          <div className="space-y-2.5">
            {BEST_PRODUCTS.map((b, i) => {
              const pr = SAMPLE_PRODUCTS.find((p) => p.id === b.id)!
              return (
                <div key={b.id} className="flex items-center gap-3">
                  <span className="w-4 text-[12px] font-bold text-ink-3">{i + 1}</span>
                  <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full" style={{ background: pillBg(pr.color) }}>
                    <ProductVisual v={pr.visual} size={pr.visual.kind === 'image' ? 36 : 26} ring={false} />
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className="flex justify-between text-[13.5px]">
                      <span className="truncate font-semibold">{pr.name}</span>
                      <span className="tnum font-bold">{inr(b.v)}</span>
                    </div>
                    <div className="mt-1 flex items-center gap-2">
                      <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-surface-2">
                        <div className="h-full rounded-full bg-primary" style={{ width: `${(b.v / BEST_PRODUCTS[0].v) * 100}%` }} />
                      </div>
                      <span className="tnum w-16 text-right text-[11px] text-ink-3">{b.qty}</span>
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        </Card>
        <Card>
          <h3 className="mb-3 text-[15px] font-bold">Best-selling categories</h3>
          <div className="flex flex-wrap gap-2">
            {BEST_CATS.map((c) => (
              <div key={c.name} className="rounded-[18px] px-3.5 py-2" style={{ background: pillBg(c.c as ColorKey) }}>
                <p className="text-[12px] font-semibold">{c.name}</p>
                <p className="tnum text-[14px] font-bold">{compact(c.v)}</p>
              </div>
            ))}
          </div>
        </Card>
        <Card>
          <h3 className="mb-3 text-[15px] font-bold">Compared with {st.prevLabel}</h3>
          {[
            ['Sales', st.total, st.prev],
            ['Bills', st.bills, Math.round(st.bills * 0.93)],
            ['Average bill', Math.round(st.total / st.bills), Math.round(st.prev / (st.bills * 0.93))],
          ].map(([l, a, b]) => {
            const d = (((a as number) - (b as number)) / (b as number)) * 100
            return (
              <div key={l as string} className="tnum flex items-center justify-between border-t border-line/60 py-2 text-[13.5px] first:border-0">
                <span className="text-ink-2">{l}</span>
                <span className="flex items-center gap-3">
                  <span className="text-ink-3">{l === 'Bills' ? b : inr(b as number)}</span>
                  <span className="font-bold">{l === 'Bills' ? a : inr(a as number)}</span>
                  <span className={cx('w-14 text-right text-[12px] font-bold', d >= 0 ? 'text-primary' : 'text-danger')}>
                    {d >= 0 ? '+' : ''}
                    {d.toFixed(1)}%
                  </span>
                </span>
              </div>
            )
          })}
        </Card>
      </div>
    </div>
  )
}

function DateRange() {
  const { set } = useApp()
  const [a, setA] = useState(1)
  const [b, setB] = useState(15)
  const pick = (d: number) => {
    if (a && b) {
      setA(d)
      setB(0)
    } else if (d < a) setA(d)
    else setB(d)
  }
  const days = Array.from({ length: 30 }, (_, i) => i + 1)
  return (
    <Sheet
      title="Choose dates"
      sub={`${a} Nov${b ? ` – ${b} Nov 2025` : ' · pick an end date'}`}
      footer={
        <Btn size="lg" full disabled={!b} onClick={() => set((x) => ({ ...x, salesRange: 'custom', sheet: null }))}>
          Show sales
        </Btn>
      }
    >
      <div className="no-scrollbar -mx-5 mb-4 flex gap-2 overflow-x-auto px-5">
        {['Last 7 days', 'Last 30 days', 'This quarter', 'Last month', 'Financial year'].map((l, i) => (
          <Choice key={l} active={i === 3}>
            {l}
          </Choice>
        ))}
      </div>
      <div className="rounded-[24px] bg-surface p-3 shadow-e1">
        <div className="mb-2 flex items-center justify-between">
          <IconBtn icon={ChevronLeft} label="Previous month" size={40} />
          <span className="text-[15px] font-bold">November 2025</span>
          <IconBtn icon={ChevronRight} label="Next month" size={40} />
        </div>
        <div className="grid grid-cols-7 text-center text-[11px] font-bold text-ink-3">
          {['S', 'M', 'T', 'W', 'T', 'F', 'S'].map((d, i) => (
            <span key={i} className="py-1">
              {d}
            </span>
          ))}
        </div>
        <div className="tnum grid grid-cols-7 gap-y-1 text-center text-[13px]">
          {Array.from({ length: 6 }).map((_, i) => (
            <span key={`e${i}`} />
          ))}
          {days.map((d) => {
            const inR = b && d > a && d < b
            const edge = d === a || d === b
            return (
              <button key={d} type="button" onClick={() => pick(d)} className={cx('mx-auto grid h-10 w-full place-items-center', !!inR && 'bg-primary-soft', d === a && !!b && 'rounded-l-full bg-primary-soft', d === b && 'rounded-r-full bg-primary-soft')}>
                <span className={cx('grid h-9 w-9 place-items-center rounded-full font-semibold', edge && 'bg-primary text-on-primary')}>{d}</span>
              </button>
            )
          })}
        </div>
      </div>
    </Sheet>
  )
}

function StatsScreen() {
  const { nav } = useApp()
  return <SalesView onBack={nav.pop} />
}

export const tabs = { sales: () => <SalesView /> }
export const screens = { stats: StatsScreen }
export const sheets = { dateRange: DateRange }
