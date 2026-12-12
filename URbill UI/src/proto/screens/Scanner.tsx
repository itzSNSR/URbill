import { useEffect, useRef, useState } from 'react'
import {
  ArrowRight,
  Camera,
  CameraOff,
  Check,
  CircleCheck,
  Flashlight,
  FlashlightOff,
  Keyboard,
  Link2,
  PackageSearch,
  Plus,
  RefreshCw,
  ScanBarcode,
  TriangleAlert,
  X,
} from 'lucide-react'
import { cartSubtotal, findByBarcode, inr, isWeighted, normBarcode, unitSuffix } from '../data'
import { type AppState, useApp } from '../state'
import { Btn, Choice, EmptyState, IconBtn, Illus, ProductVisual, SearchField, Sheet, cx, pillBg, pillInk } from '../ui'
import { addDraftBarcode, draftFrom } from './Items'

type Mode = 'bill' | 'assign'

/** Prototype-only: demo barcodes that stand in for the camera. Native build uses CameraX + ML Kit. */
const DEMO_BILL = [
  { label: 'Milk', code: '8901262010016' },
  { label: 'Bread', code: '8904004400113' },
  { label: 'Coconut Oil', code: '0890123456782' },
  { label: 'Chicken · weighed', code: '2100160000004' },
  { label: 'Unknown item', code: '8901058851298' },
]
const DEMO_ASSIGN = [
  { label: 'New barcode', code: '8901058851298' },
  { label: 'Milk’s barcode', code: '8901262010016' },
]

function beep() {
  try {
    const a = new AudioContext()
    const o = a.createOscillator()
    const g = a.createGain()
    o.frequency.value = 1760
    g.gain.value = 0.04
    o.connect(g)
    g.connect(a.destination)
    o.start()
    o.stop(a.currentTime + 0.07)
    window.setTimeout(() => a.close(), 250)
  } catch {
    /* audio unavailable */
  }
}

/** Shared scan handler used by the camera simulation, manual entry and the denied/error fallbacks. */
export function useScanHandler(mode: Mode) {
  const { s, set, nav, act, interactive } = useApp()
  const last = useRef<{ code: string; t: number } | null>(null)
  const [hint, setHint] = useState('')
  const [flashOk, setFlashOk] = useState(0)
  const handle = (raw: string) => {
    const code = normBarcode(raw)
    if (!code) return
    const now = Date.now()
    // Same barcode still in frame → ignore until it leaves (1.5 s cooldown).
    if (last.current && last.current.code === code && now - last.current.t < 1500) {
      setHint('Same barcode still in view. Move it away to add it again.')
      return
    }
    last.current = { code, t: now }
    setHint('')
    if (s.barcode.vibrate) navigator.vibrate?.(18)
    if (s.barcode.sound && interactive) beep()
    setFlashOk((n) => n + 1)

    if (mode === 'assign') {
      addDraftBarcode(set, code, 1)
      nav.toast(`Barcode ${code} added`)
      return
    }
    const product = findByBarcode(s.products, code)
    if (!product) return nav.sheet('scanUnknown', { code })
    if (isWeighted(product.unit)) return nav.sheet('qty', { productId: product.id, fromScan: code })
    act.addToCart(product)
    set((x) => {
      const inCart = x.cart.filter((l) => l.productId === product.id).reduce((a, l) => a + l.qty, 0)
      return {
        ...x,
        lastScan: { productId: product.id, code, added: 1, inCart, at: now },
        stack: x.barcode.continuous ? x.stack : x.stack.filter((o) => o.type !== 'scanner'),
      }
    })
    if (!s.barcode.continuous) nav.toast(`${product.name} added — ${inr(product.price, true)}`)
  }
  return { handle, hint, flashOk }
}

function ManualEntry({ onSubmit, autoFocus, initial = '', dark }: { onSubmit: (c: string) => void; autoFocus?: boolean; initial?: string; dark?: boolean }) {
  const [v, setV] = useState(initial)
  const submit = () => {
    if (!normBarcode(v)) return
    onSubmit(v)
    setV('')
  }
  return (
    <form
      className="flex items-center gap-2"
      onSubmit={(e) => {
        e.preventDefault()
        submit()
      }}
    >
      <label className={cx('flex h-12 flex-1 items-center gap-2.5 rounded-full px-4 focus-within:ring-2 focus-within:ring-primary', dark ? 'bg-white/10 text-white' : 'bg-surface shadow-e1')}>
        <Keyboard size={18} className={dark ? 'text-white/60' : 'text-ink-3'} />
        <input
          value={v}
          autoFocus={autoFocus}
          inputMode="numeric"
          onChange={(e) => setV(e.target.value)}
          placeholder="Type barcode number"
          aria-label="Barcode number"
          className={cx('tnum h-full min-w-0 flex-1 bg-transparent font-mono text-[15px] tracking-wide outline-none', dark ? 'placeholder:text-white/45' : 'text-ink placeholder:text-ink-3 placeholder:font-sans')}
        />
      </label>
      <IconBtn icon={ArrowRight} label="Add barcode" tone="primary" size={48} onClick={submit} />
    </form>
  )
}

function CameraBackdrop({ dim }: { dim?: boolean }) {
  return (
    <div className="absolute inset-0 overflow-hidden" aria-hidden>
      <div className="absolute inset-0" style={{ background: 'radial-gradient(110% 70% at 20% 15%, #3c4a3f 0%, transparent 60%), radial-gradient(90% 60% at 85% 55%, #574530 0%, transparent 62%), radial-gradient(80% 50% at 40% 95%, #2b3540 0%, transparent 60%), #121512' }} />
      {/* a product carton seen by the camera */}
      <div className="absolute top-[150px] left-1/2 h-[230px] w-[250px] -translate-x-1/2 rotate-[-4deg] rounded-[18px] bg-[#e9e4d6] opacity-[0.22] blur-[1.5px]">
        <div className="absolute top-[78px] left-1/2 h-[64px] w-[150px] -translate-x-1/2 rounded bg-white" style={{ backgroundImage: 'repeating-linear-gradient(90deg,#111 0 2px,transparent 2px 4px,#111 4px 5px,transparent 5px 8px,#111 8px 11px,transparent 11px 13px)' }} />
      </div>
      <div className={cx('absolute inset-0 bg-black', dim ? 'opacity-70' : 'opacity-25')} />
    </div>
  )
}

function PermissionPrompt() {
  const { set, nav } = useApp()
  return (
    <div className="absolute inset-0 bg-black">
      <CameraBackdrop dim />
      <div className="absolute inset-x-0 top-[120px] px-8 text-center text-white/85">
        <ScanBarcode size={30} className="mx-auto" />
        <p className="mt-3 text-[14px] leading-relaxed">URbill uses the camera only to read barcodes. Nothing is photographed or saved.</p>
      </div>
      <div className="absolute inset-x-5 bottom-10">
        <div className="anim-pop rounded-[28px] bg-[#ECEFE8] p-6 text-[#1b1d1b] dark:bg-[#2a2f2a] dark:text-[#e6eae3]">
          <span className="mx-auto grid h-10 w-10 place-items-center text-[#246B50] dark:text-[#8BD5B0]">
            <Camera size={26} />
          </span>
          <p className="mt-2 text-center text-[18px] leading-snug">
            Allow <b>URbill</b> to take pictures and record video?
          </p>
          <div className="mt-5 space-y-2">
            {[
              ['While using the app', 'granted'],
              ['Only this time', 'granted'],
              ["Don't allow", 'denied'],
            ].map(([l, v]) => (
              <button
                key={l}
                type="button"
                onClick={() => (v === 'denied' ? set((x) => ({ ...x, camPerm: 'denied' })) : set((x) => ({ ...x, camPerm: 'granted' })))}
                className="h-12 w-full rounded-full bg-[#DCE3D8] text-[14px] font-semibold text-[#1b3a2c] hover:brightness-95 dark:bg-[#3a423a] dark:text-[#cfe9db]"
              >
                {l}
              </button>
            ))}
          </div>
        </div>
        <p className="mt-3 text-center text-[11px] text-white/55">Android system dialog · shown the first time a scanner opens</p>
      </div>
      <div className="absolute top-[44px] left-3">
        <IconBtn icon={X} label="Close scanner" onClick={nav.pop} size={44} className="bg-black/40 text-white hover:bg-black/60" />
      </div>
    </div>
  )
}

function Fallback({ kind, mode }: { kind: 'denied' | 'error'; mode: Mode }) {
  const { set, nav } = useApp()
  const { handle } = useScanHandler(mode)
  const denied = kind === 'denied'
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="flex items-center gap-2 px-3 pt-[46px]">
        <IconBtn icon={X} label="Close scanner" onClick={nav.pop} size={44} />
        <span className="text-[16px] font-bold">{mode === 'assign' ? 'Scan product barcode' : 'Scan barcode'}</span>
      </div>
      <div className="flex-1 px-4 pt-6">
        <EmptyState
          icon={denied ? CameraOff : TriangleAlert}
          tone={denied ? 1 : 4}
          title={denied ? 'Camera access is off' : 'Camera unavailable'}
          body={denied ? 'Allow the camera in Android Settings → Apps → URbill → Permissions. You can still type barcodes below.' : 'Another app may be using the camera, or it could not start. Billing still works; type the barcode or try again.'}
          action={
            denied ? (
              <Btn variant="tonal" onClick={() => (set((x) => ({ ...x, camPerm: 'granted' })), nav.toast('Opened Android app settings'))}>
                Open app settings
              </Btn>
            ) : (
              <Btn variant="tonal" icon={RefreshCw} onClick={() => set((x) => ({ ...x, camError: false }))}>
                Try again
              </Btn>
            )
          }
        />
      </div>
      <div className="space-y-3 rounded-t-[32px] bg-surface-2 px-4 pt-5 pb-9">
        <p className="px-1 text-[13px] font-semibold text-ink-2">Enter barcode manually</p>
        <ManualEntry onSubmit={handle} />
        {mode === 'bill' && (
          <Btn variant="outline" full onClick={nav.pop}>
            Back to bill
          </Btn>
        )}
      </div>
    </div>
  )
}

function RecentScan({ s }: { s: AppState }) {
  const ls = s.lastScan
  const p = ls && s.products.find((x) => x.id === ls.productId)
  if (!ls || !p)
    return (
      <div className="flex h-[68px] items-center gap-3 rounded-[24px] border border-dashed border-line px-4 text-[13px] text-ink-3">
        <ScanBarcode size={20} /> Scanned items appear here and go straight into the current bill.
      </div>
    )
  const weighted = isWeighted(p.unit)
  return (
    <div key={ls.at} className="anim-pop flex items-center gap-3 rounded-[24px] p-1.5 pr-3 shadow-e1" style={{ background: pillBg(p.color), color: pillInk(p.color) }}>
      <ProductVisual v={p.visual} size={52} name={p.name} />
      <div className="min-w-0 flex-1">
        <p className="truncate text-[15px] font-bold">{p.name} added</p>
        <p className="tnum text-[13px] opacity-75">
          {weighted ? `${ls.added} ${p.unit}` : `+${ls.added}`} · {inr(p.price, true)}
          {unitSuffix(p.unit, p.customUnit)}
        </p>
      </div>
      <div className="text-right">
        <span className="ml-auto grid h-8 w-8 place-items-center rounded-full bg-primary text-on-primary">
          <Check size={17} strokeWidth={3} />
        </span>
        {!weighted && <p className="tnum mt-0.5 text-[11px] font-bold opacity-75">In bill ×{ls.inCart}</p>}
      </div>
    </div>
  )
}

function Scanner({ p }: { p?: { mode?: Mode; manual?: string; flash?: boolean; success?: boolean } }) {
  const { s, nav, interactive } = useApp()
  const mode: Mode = p?.mode ?? 'bill'
  const [flash, setFlash] = useState(!!p?.flash)
  const [manual, setManual] = useState(p?.manual !== undefined)
  const { handle, hint, flashOk } = useScanHandler(mode)
  const [ok, setOk] = useState(!!p?.success)
  useEffect(() => {
    if (!flashOk) return
    setOk(true)
    const t = window.setTimeout(() => setOk(false), 450)
    return () => window.clearTimeout(t)
  }, [flashOk])

  if (s.camPerm === 'unknown') return <PermissionPrompt />
  if (s.camPerm === 'denied') return <Fallback kind="denied" mode={mode} />
  if (s.camError) return <Fallback kind="error" mode={mode} />

  const items = s.cart.length
  const total = cartSubtotal(s.cart)
  const demos = mode === 'bill' ? DEMO_BILL : DEMO_ASSIGN
  return (
    <div className="absolute inset-0 overflow-hidden bg-black text-white">
      <CameraBackdrop />
      {flash && <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(60%_40%_at_50%_30%,rgba(255,250,220,0.22),transparent)]" />}

      {/* header */}
      <div className="absolute inset-x-0 top-[44px] z-10 flex items-center gap-2 px-3">
        <IconBtn icon={X} label="Close scanner" onClick={nav.pop} size={44} className="bg-black/40 text-white hover:bg-black/60" />
        <div className="min-w-0 flex-1 text-center">
          <p className="text-[16px] font-bold">{mode === 'assign' ? 'Scan product barcode' : 'Scan barcode'}</p>
        </div>
        <IconBtn icon={flash ? Flashlight : FlashlightOff} label={flash ? 'Turn flashlight off' : 'Turn flashlight on'} onClick={() => setFlash(!flash)} size={44} className={flash ? 'bg-[#FFF0C2] text-[#4a3a00]' : 'bg-black/40 text-white hover:bg-black/60'} />
      </div>
      <div className="absolute inset-x-0 top-[96px] z-10 flex justify-center gap-2">
        <span className="rounded-full bg-black/45 px-2.5 py-1 font-mono text-[10px] font-semibold tracking-wider text-white/75">SIMULATED CAMERA PREVIEW</span>
        {mode === 'bill' && s.barcode.continuous && (
          <span className="flex items-center gap-1.5 rounded-full bg-primary/90 px-2.5 py-1 text-[11px] font-bold text-on-primary">
            <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-on-primary" /> Continuous
          </span>
        )}
      </div>

      {/* scan frame */}
      <div className={cx('absolute top-[150px] left-1/2 h-[180px] w-[272px] -translate-x-1/2 rounded-[30px] transition-shadow duration-200', ok ? 'shadow-[0_0_0_4px_var(--app-primary),0_0_40px_var(--app-primary)]' : 'shadow-[0_0_0_9999px_rgba(0,0,0,0.38)]')}>
        {(['top-0 left-0 border-t-4 border-l-4 rounded-tl-[30px]', 'top-0 right-0 border-t-4 border-r-4 rounded-tr-[30px]', 'bottom-0 left-0 border-b-4 border-l-4 rounded-bl-[30px]', 'bottom-0 right-0 border-r-4 border-b-4 rounded-br-[30px]'] as const).map((c) => (
          <span key={c} className={cx('absolute h-10 w-10 border-white', c)} />
        ))}
        <span className="anim-scanline absolute inset-x-6 h-[2px] rounded-full bg-[#8BD5B0] shadow-[0_0_14px_3px_rgba(139,213,176,0.7)]" />
        {ok && (
          <span className="anim-pop absolute inset-0 grid place-items-center">
            <span className="grid h-14 w-14 place-items-center rounded-full bg-primary text-on-primary shadow-e3">
              <Check size={30} strokeWidth={3} />
            </span>
          </span>
        )}
      </div>
      <p className={cx('absolute inset-x-8 top-[344px] text-center text-[13px] leading-snug', hint ? 'font-semibold text-[#FFF0C2]' : 'text-white/80')}>
        {hint || (mode === 'assign' ? 'Point at the product barcode to link it.' : 'Point at a barcode. It scans automatically.')}
      </p>

      {/* bottom panel */}
      <div className="absolute inset-x-0 bottom-0 rounded-t-[32px] bg-bg px-4 pt-4 pb-8 text-ink shadow-e3">
        <div className="mb-3 rounded-[20px] border border-dashed border-warn/50 bg-warn-soft/40 p-2.5">
          <p className="mb-1.5 px-1 font-mono text-[10px] font-bold tracking-wider text-warn">PROTOTYPE · TAP TO SIMULATE A SCAN</p>
          <div className="no-scrollbar -mx-2.5 flex gap-1.5 overflow-x-auto px-2.5">
            {demos.map((d) => (
              <Choice key={d.code} onClick={() => handle(d.code)} className="h-9 bg-surface px-3 text-[12.5px] shadow-e1">
                <ScanBarcode size={14} /> {d.label}
              </Choice>
            ))}
          </div>
        </div>

        {mode === 'bill' && (
          <div className="mb-3">
            <RecentScan s={s} />
          </div>
        )}

        {manual ? (
          <div className="anim-fade mb-3">
            <ManualEntry onSubmit={handle} initial={p?.manual} autoFocus={interactive && p?.manual === undefined} />
          </div>
        ) : (
          <button type="button" onClick={() => setManual(true)} className="mb-3 flex h-11 w-full items-center justify-center gap-2 rounded-full text-[13.5px] font-semibold text-primary hover:bg-primary-soft/50">
            <Keyboard size={17} /> Barcode damaged? Enter number
          </button>
        )}

        {mode === 'bill' ? (
          <div className="flex items-center gap-3">
            <div className="min-w-0 flex-1 pl-1">
              <p className="text-[12px] font-semibold text-ink-3">{items === 1 ? '1 item' : `${items} items`} in bill</p>
              <p key={total} className="anim-fade tnum text-[20px] leading-tight font-bold">
                {inr(total, true)}
              </p>
            </div>
            <Btn size="lg" icon={CircleCheck} onClick={nav.pop}>
              Done Scanning
            </Btn>
          </div>
        ) : (
          <Btn variant="outline" size="lg" full onClick={nav.pop}>
            Cancel
          </Btn>
        )}
      </div>
    </div>
  )
}

function ScanUnknown({ p }: { p: { code: string } }) {
  const { set, nav } = useApp()
  return (
    <Sheet>
      <div className="text-center">
        <Illus icon={PackageSearch} tone={1} size={104} />
        <h2 className="mt-3 text-[20px] font-bold tracking-[-0.01em]">Product not found</h2>
        <p className="mt-1 text-[13.5px] text-ink-2">No item in your store has this barcode yet.</p>
        <p className="tnum mx-auto mt-3 w-fit rounded-full bg-surface-2 px-4 py-2 font-mono text-[16px] font-semibold tracking-[0.12em]">{p.code}</p>
      </div>
      <div className="mt-5 space-y-2">
        <Btn
          size="lg"
          full
          icon={Plus}
          onClick={() =>
            set((x) => ({
              ...x,
              sheet: null,
              stack: [...x.stack, { type: 'editor', p: { fromScan: p.code, draft: { ...draftFrom(), barcodes: [p.code] } } }],
            }))
          }
        >
          Create new item
        </Btn>
        <Btn variant="tonal" size="lg" full icon={Link2} onClick={() => nav.sheet('scanLink', { code: p.code })}>
          Link to existing item
        </Btn>
        <div className="grid grid-cols-2 gap-2">
          <Btn variant="outline" icon={RefreshCw} onClick={nav.closeSheet}>
            Scan again
          </Btn>
          <Btn variant="text" onClick={() => set((x) => ({ ...x, sheet: null, stack: x.stack.filter((o) => o.type !== 'scanner') }))}>
            Cancel
          </Btn>
        </div>
      </div>
    </Sheet>
  )
}

function ScanLink({ p }: { p: { code: string; q?: string; selected?: string } }) {
  const { s, set, nav, act } = useApp()
  const [q, setQ] = useState(p.q ?? '')
  const [sel, setSel] = useState<string | null>(p.selected ?? null)
  const list = s.products.filter((x) => x.name.toLowerCase().includes(q.toLowerCase()))
  const link = () => {
    const pr = s.products.find((x) => x.id === sel)
    if (!pr) return
    set((x) => ({ ...x, products: x.products.map((k) => (k.id === pr.id ? { ...k, barcodes: [...(k.barcodes ?? []), p.code] } : k)) }))
    if (isWeighted(pr.unit)) return nav.sheet('qty', { productId: pr.id, fromScan: p.code })
    act.addToCart(pr)
    set((x) => ({ ...x, sheet: null, lastScan: { productId: pr.id, code: p.code, added: 1, inCart: x.cart.filter((l) => l.productId === pr.id).reduce((a, l) => a + l.qty, 0), at: Date.now() } }))
    nav.toast(`Barcode linked to ${pr.name} · added to bill`)
  }
  return (
    <Sheet
      tall
      title="Link barcode to an item"
      sub={<span className="font-mono tracking-wider">{p.code}</span>}
      footer={
        <Btn size="lg" full icon={Link2} disabled={!sel} onClick={link}>
          Link and add to bill
        </Btn>
      }
    >
      <div className="sticky top-0 z-10 -mx-5 bg-bg px-5 pb-3">
        <SearchField value={q} onChange={setQ} placeholder="Search your products" />
        <p className="mt-2 px-1 text-[12px] text-ink-3">An item can have several barcodes, for example different pack sizes or brands.</p>
      </div>
      <div className="space-y-2" role="radiogroup">
        {list.map((pr) => {
          const on = sel === pr.id
          return (
            <button
              key={pr.id}
              type="button"
              role="radio"
              aria-checked={on}
              onClick={() => setSel(pr.id)}
              className={cx('press flex w-full items-center gap-3 rounded-[24px] p-1.5 pr-3 text-left', on ? 'bg-primary-soft ring-2 ring-primary' : 'bg-surface shadow-e1')}
            >
              <span className="grid h-12 w-12 shrink-0 place-items-center rounded-full" style={{ background: pillBg(pr.color), color: pillInk(pr.color) }}>
                <ProductVisual v={pr.visual} size={pr.visual.kind === 'image' ? 48 : 36} ring={false} name={pr.name} />
              </span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[14px] font-semibold">{pr.name}</span>
                <span className="tnum block text-[12px] text-ink-3">
                  {inr(pr.price)}
                  {unitSuffix(pr.unit, pr.customUnit)} · {pr.barcodes?.length ? `${pr.barcodes.length} barcode${pr.barcodes.length > 1 ? 's' : ''}` : 'No barcode'}
                </span>
              </span>
              <span className={cx('grid h-[22px] w-[22px] place-items-center rounded-full border-2', on ? 'border-primary' : 'border-ink-3')}>{on && <span className="h-[11px] w-[11px] rounded-full bg-primary" />}</span>
            </button>
          )
        })}
      </div>
    </Sheet>
  )
}

export const screens = { scanner: Scanner }
export const sheets = { scanUnknown: ScanUnknown, scanLink: ScanLink }
