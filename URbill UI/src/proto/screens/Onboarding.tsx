import { useEffect, useRef, useState } from 'react'
import {
  ArrowRight,
  Camera,
  Check,
  ChevronDown,
  Cloud,
  FileArchive,
  HardDrive,
  Image as ImageIcon,
  Lock,
  RotateCcw,
  Smartphone,
  Store as StoreIcon,
  Trash2,
  TriangleAlert,
  Type,
} from 'lucide-react'
import { baseState, useApp } from '../state'
import { Btn, Card, Checkbox, Dialog, Field, Note, Screen, Sheet, Spinner, StoreLogo, Toggle, TopBar, cx } from '../ui'
import { SAMPLE_BILLS, SAMPLE_PRODUCTS, inr, unitSuffix, type Visual } from '../data'
import { Sparkles } from 'lucide-react'

/**
 * First launch shows URbill. Once a store exists, the owner's name + logo lead and
 * "URbill by SNSR" stays as a quiet credit at the bottom.
 */
function Splash({ p }: { p?: { personal?: boolean } }) {
  const { s, nav, interactive } = useApp()
  const personal = !!p?.personal
  useEffect(() => {
    if (!interactive) return
    const t = window.setTimeout(() => nav.replace('welcome'), 1600)
    return () => window.clearTimeout(t)
  }, [interactive])
  return (
    <div className="absolute inset-0 flex flex-col items-center justify-center bg-primary text-on-primary">
      <div className="anim-pop grid h-24 w-24 place-items-center rounded-[32px] bg-on-primary/15">
        <StoreLogo v={personal ? s.store.logo : null} size={64} />
      </div>
      <h1 className="mt-5 text-[26px] font-bold tracking-[-0.02em]">{personal ? s.store.appName : 'URbill'}</h1>
      <p className="mt-1 text-[14px] opacity-80">{personal ? s.store.name : 'Fast offline billing for your shop'}</p>
      <div className="mt-10 h-1 w-24 overflow-hidden rounded-full bg-on-primary/20">
        <div className="skeleton h-full w-full opacity-60" />
      </div>
      <p className="absolute bottom-10 text-[12px] font-semibold opacity-75">URbill by SNSR</p>
    </div>
  )
}

function Welcome() {
  const { nav } = useApp()
  return (
    <div className="absolute inset-0 flex flex-col bg-bg px-5 pt-14 pb-10">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <StoreLogo v={null} size={36} />
          <span className="leading-tight">
            <span className="block text-[16px] font-bold tracking-[-0.01em]">URbill</span>
            <span className="block text-[11px] font-semibold text-ink-3">by SNSR</span>
          </span>
        </div>
        <button type="button" className="flex h-10 items-center gap-1 rounded-full bg-surface px-3.5 text-[13px] font-semibold shadow-e1">
          English <ChevronDown size={15} />
        </button>
      </div>
      <div className="mt-6 overflow-hidden rounded-[32px] bg-[#FBF7EF]">
        <img src="/img/shop.webp" alt="Illustration of a shop counter with a phone showing a bill" className="h-[250px] w-full object-cover" />
      </div>
      <h1 className="mt-7 text-[28px] leading-[1.15] font-bold tracking-[-0.025em]">
        Billing that feels like <span className="text-primary">your own</span> shop.
      </h1>
      <p className="mt-3 text-[15px] leading-relaxed text-ink-2">Works fully offline. No login, no subscription, no ads. Your data stays on your phone. After setup, URbill carries your store's name and logo.</p>
      <div className="mt-auto space-y-3">
        <Btn size="lg" full icon={StoreIcon} onClick={() => nav.push('setup')}>
          Create new store
        </Btn>
        <Btn size="lg" full variant="outline" icon={RotateCcw} onClick={() => nav.push('restore')}>
          Restore existing store
        </Btn>
      </div>
    </div>
  )
}

function BrandPreview({ name, appName, logo }: { name: string; appName: string; logo: Visual | null }) {
  return (
    <div className="grid grid-cols-[1fr_96px] gap-3">
      <div className="rounded-[20px] bg-surface-2 p-3">
        <p className="mb-2 text-[11px] font-bold tracking-wider text-ink-3 uppercase">App bar</p>
        <div className="flex h-11 items-center gap-2 rounded-full bg-surface px-1.5 shadow-e1">
          <StoreLogo v={logo} size={32} />
          <span className="truncate text-[14px] font-bold">{name || 'Store name'}</span>
        </div>
      </div>
      <div className="flex flex-col items-center justify-center rounded-[20px] bg-[linear-gradient(160deg,#9BC5AE,#557F8C)] p-2 text-white">
        <StoreLogo v={logo} size={44} />
        <span className="mt-1.5 line-clamp-2 text-center text-[11px] leading-tight font-medium drop-shadow">{appName || 'App name'}</span>
      </div>
    </div>
  )
}

function Setup({ p }: { p?: { name?: string; custom?: boolean; appName?: string; focus?: string; error?: boolean } }) {
  const { s, set, nav, interactive } = useApp()
  const [name, setName] = useState(p?.name ?? '')
  const [address, setAddress] = useState('')
  const [phone, setPhone] = useState('')
  const [gstin, setGstin] = useState('')
  const [custom, setCustom] = useState(!!p?.custom)
  const [appName, setAppName] = useState(p?.appName ?? '')
  const [shortcut, setShortcut] = useState(true)
  const [err, setErr] = useState(!!p?.error)
  const scroller = useRef<HTMLDivElement>(null)
  const brand = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (p?.focus === 'branding' && scroller.current && brand.current) scroller.current.scrollTop = brand.current.offsetTop - 12
  }, [])
  const suggested = name.trim() ? `${name.trim()} Bill` : ''
  const finalApp = custom && appName.trim() ? appName.trim() : suggested
  const submit = () => {
    if (!name.trim()) return setErr(true)
    set((x) => ({
      ...x,
      store: { ...x.store, name: name.trim(), appName: finalApp, customAppName: custom, address, phone, gstin },
      products: SAMPLE_PRODUCTS,
      categories: [{ id: 'all', name: 'All' }, ...x.categories.filter((c) => c.id !== 'all')],
      bills: SAMPLE_BILLS,
      cart: [],
      activeCat: 'all',
      defaultCat: 'all',
      sampleMode: true,
      stack: [{ type: 'samples' }],
      tab: 'billing',
    }))
    nav.toast(shortcut ? 'Store ready · Shortcut added to home screen' : 'Store ready. Choose how to start.')
  }
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 pt-[42px]">
        <TopBar title="Set up your store" sub="Takes less than a minute" onBack={nav.pop} />
      </div>
      <div ref={scroller} className="no-scrollbar relative min-h-0 flex-1 space-y-5 overflow-y-auto px-4 pt-5 pb-6">
        <div className="flex items-center gap-4">
          <button
            type="button"
            onClick={() => nav.sheet('logoPick')}
            className="press relative grid h-20 w-20 shrink-0 place-items-center rounded-full border-2 border-dashed border-ink-3 bg-surface"
            aria-label="Add store logo"
          >
            {s.store.logo ? <StoreLogo v={s.store.logo} size={72} /> : <Camera size={26} className="text-ink-3" />}
            <span className="absolute -right-0.5 -bottom-0.5 grid h-7 w-7 place-items-center rounded-full bg-primary text-on-primary shadow-e1">
              <ImageIcon size={14} />
            </span>
          </button>
          <div>
            <p className="text-[15px] font-semibold">Store logo</p>
            <p className="text-[13px] leading-snug text-ink-3">Optional. Shown on bills and the app bar.</p>
          </div>
        </div>
        <Field
          label="Store name *"
          value={name}
          autoFocus={interactive && !p?.name}
          onChange={(v) => {
            setName(v)
            setErr(false)
          }}
          placeholder="e.g. Royal Supermarket"
          error={err && 'Enter your store name to continue'}
        />
        <Field label="Store address" optional value={address} onChange={setAddress} placeholder="Shop no., street, town" multiline />
        <div className="grid grid-cols-2 gap-3">
          <Field label="Phone" optional value={phone} onChange={setPhone} placeholder="98470 00000" inputMode="tel" />
          <Field label="Tax number" optional value={gstin} onChange={(v) => setGstin(v.toUpperCase().slice(0, 30))} placeholder="GSTIN / VATIN" hint="Shown on bills only if enabled." />
        </div>

        <div ref={brand}>
          <Card className="space-y-4">
            <div className="flex items-start gap-3">
              <div className="flex-1">
                <p className="text-[15px] font-bold">Customize app name</p>
                <p className="mt-0.5 text-[13px] leading-snug text-ink-3">
                  {suggested ? (
                    <>
                      Suggested: <b className="text-ink">{suggested}</b>
                    </>
                  ) : (
                    'We will suggest one from your store name'
                  )}
                </p>
              </div>
              <Toggle on={custom} onChange={setCustom} label="Customize app name" />
            </div>
            {custom && <Field label="App display name" value={appName} onChange={setAppName} placeholder={suggested || 'My Shop Bill'} hint="Used inside the app, on bills and on your shortcut." />}
            <BrandPreview name={name} appName={finalApp} logo={s.store.logo} />
            <div className="border-t border-line/70 pt-1">
              <Checkbox on={shortcut} onChange={setShortcut} label="Add a personalized home screen shortcut" />
              <p className="-mt-1 pl-[34px] text-[12px] leading-snug text-ink-3">
                Adds a shortcut with your name and logo. The installed app keeps its original icon and name in the app drawer.
              </p>
            </div>
          </Card>
        </div>
      </div>
      <div className="shrink-0 border-t border-line/60 px-4 pt-3 pb-8">
        <Btn size="lg" full trailing={ArrowRight} onClick={submit}>
          Start billing
        </Btn>
      </div>
    </div>
  )
}

function LogoPick() {
  const { s, set, nav } = useApp()
  const pick = (logo: Visual | null) => {
    set((x) => ({ ...x, store: { ...x.store, logo } }))
    nav.closeSheet()
  }
  const emojis = ['🛒', '🏪', '🍗', '🐟', '🥬', '🍞', '🥛', '🧺']
  return (
    <Sheet title="Store logo" sub="Pick a photo, or use an emoji for now">
      <div className="grid grid-cols-3 gap-2.5">
        {[
          { i: Camera, l: 'Camera', bg: 'var(--p-blue)' },
          { i: ImageIcon, l: 'Gallery', bg: 'var(--p-mint)' },
          { i: Type, l: 'Initials', bg: 'var(--p-lavender)' },
        ].map(({ i: I, l, bg }) => (
          <button
            key={l}
            type="button"
            onClick={() => (l === 'Initials' ? pick(null) : pick({ kind: 'image', src: '/img/chicken-flat.webp', style: 'flat' }))}
            className="press flex h-24 flex-col items-center justify-center gap-2 rounded-[22px] text-[13px] font-semibold"
            style={{ background: bg }}
          >
            <I size={24} />
            {l}
          </button>
        ))}
      </div>
      <p className="mt-5 mb-2 text-[13px] font-semibold text-ink-2">Emoji logo</p>
      <div className="grid grid-cols-8 gap-1.5">
        {emojis.map((e) => (
          <button
            key={e}
            type="button"
            onClick={() => pick({ kind: 'emoji', value: e })}
            className={cx(
              'press grid aspect-square place-items-center rounded-full bg-surface text-[22px] shadow-e1',
              s.store.logo?.kind === 'emoji' && s.store.logo.value === e && 'ring-2 ring-primary',
            )}
          >
            {e}
          </button>
        ))}
      </div>
      <p className="mt-4 text-[12px] text-ink-3">Photos are cropped to a circle and stored on this phone. Square images work best.</p>
      {s.store.logo && (
        <Btn variant="dangerTonal" full icon={Trash2} className="mt-4" onClick={() => pick(null)}>
          Remove logo
        </Btn>
      )}
    </Sheet>
  )
}

const BACKUPS = [
  { f: 'MyStore_2025-12-08.urbill', meta: '2.4 MB · 186 items · 1,048 bills', where: 'Downloads', locked: false },
  { f: 'MyStore_2025-11-30.urbill', meta: '2.2 MB · 179 items · 962 bills', where: 'Google Drive', locked: true },
]

function Restore({ p }: { p?: { selected?: number; error?: boolean } }) {
  const { nav } = useApp()
  const [sel, setSel] = useState<number | null>(p?.selected ?? null)
  const [pw, setPw] = useState('')
  return (
    <Screen
      header={<TopBar title="Restore existing store" sub="From a backup file you saved" onBack={nav.pop} />}
      footer={
        <Btn size="lg" full disabled={sel === null} icon={RotateCcw} onClick={() => nav.dialog('restoreConfirm', { from: 'onboarding', file: BACKUPS[sel ?? 0].f })}>
          Restore selected backup
        </Btn>
      }
    >
      <div className="space-y-4 px-4 pt-5">
        <div className="grid grid-cols-2 gap-3">
          <button type="button" className="press rounded-[24px] bg-surface p-4 text-left shadow-e1">
            <span className="grid h-11 w-11 place-items-center rounded-full bg-mint">
              <HardDrive size={20} />
            </span>
            <p className="mt-3 text-[15px] font-bold">This phone</p>
            <p className="text-[12px] leading-snug text-ink-3">Local file</p>
          </button>
          <button type="button" className="press rounded-[24px] bg-surface p-4 text-left shadow-e1">
            <span className="grid h-11 w-11 place-items-center rounded-full bg-blue">
              <Cloud size={20} />
            </span>
            <p className="mt-3 text-[15px] font-bold">Google Drive</p>
            <p className="text-[12px] leading-snug text-ink-3">Your own account</p>
          </button>
        </div>
        <p className="px-1 pt-1 text-[12px] font-bold tracking-[0.06em] text-ink-3 uppercase">Backups found</p>
        {BACKUPS.map((b, i) => (
          <button
            key={b.f}
            type="button"
            onClick={() => setSel(i)}
            className={cx('press flex w-full items-center gap-3 rounded-[22px] bg-surface p-3 text-left shadow-e1', sel === i && 'ring-2 ring-primary')}
          >
            <span className="grid h-11 w-11 shrink-0 place-items-center rounded-full bg-surface-2">
              <FileArchive size={20} />
            </span>
            <span className="min-w-0 flex-1">
              <span className="block truncate text-[14px] font-semibold">{b.f}</span>
              <span className="block text-[12px] text-ink-3">{b.meta}</span>
              <span className="mt-1 flex gap-1.5">
                <span className={cx('rounded-full px-2 py-0.5 text-[11px] font-bold', b.where === 'Google Drive' ? 'bg-info-soft text-info' : 'bg-primary-soft text-on-primary-soft')}>
                  {b.where === 'Google Drive' ? 'Cloud' : 'Local'} · {b.where}
                </span>
                {b.locked && (
                  <span className="flex items-center gap-1 rounded-full bg-warn-soft px-2 py-0.5 text-[11px] font-bold text-warn">
                    <Lock size={11} /> Password
                  </span>
                )}
              </span>
            </span>
            {sel === i && <Check size={20} className="text-primary" />}
          </button>
        ))}
        {sel !== null && BACKUPS[sel].locked && <Field label="Backup password" value={pw} onChange={setPw} placeholder="Enter password" icon={Lock} />}
        {p?.error && (
          <Note tone="red" icon={TriangleAlert}>
            <b>This file isn't a valid backup.</b> It may be incomplete or from another app. Choose a file ending in .urbill.
          </Note>
        )}
        <Note icon={Smartphone}>Files open through Android's file picker. Drive access stays in your own Google account. No sign-in to this app is needed.</Note>
      </div>
    </Screen>
  )
}

function RestoreConfirm({ p }: { p?: { from?: string; file?: string } }) {
  const { set, nav } = useApp()
  const [busy, setBusy] = useState(false)
  const [mode, setMode] = useState<'replace' | 'merge'>('replace')
  const go = () => {
    setBusy(true)
    window.setTimeout(() => {
      set((x) => {
        const base = { ...baseState(), theme: x.theme, accent: x.accent, stack: p?.from === 'onboarding' ? [] : x.stack, tab: p?.from === 'onboarding' ? ('billing' as const) : x.tab }
        if (mode === 'merge') return { ...x, ...base, products: [...x.products, ...baseState().products], bills: [...x.bills, ...baseState().bills] }
        return base
      })
      nav.toast(mode === 'merge' ? 'Backup merged · duplicates kept once' : 'Store restored · 186 items, 1,048 bills')
    }, 1100)
  }
  return (
    <Dialog
      icon={busy ? undefined : TriangleAlert}
      tone="warn"
      title={busy ? 'Restoring…' : mode === 'merge' ? 'Merge backup into this phone?' : 'Replace data on this phone?'}
      actions={
        busy ? null : (
          <>
            <Btn variant="text" onClick={nav.closeDialog}>Cancel</Btn>
            <Btn variant={mode === 'replace' ? 'danger' : 'primary'} onClick={go}>{mode === 'merge' ? 'Merge and restore' : 'Replace and restore'}</Btn>
          </>
        )
      }
    >
      {busy ? (
        <div className="flex items-center gap-3 py-2">
          <Spinner /> Checking and restoring {p?.file ?? 'backup'}…
        </div>
      ) : (
        <>
          <p>Restore <b className="text-ink">{p?.file ?? 'the backup'}</b>. Duplicate bill numbers are skipped.</p>
          <div className="mt-3 space-y-1.5 text-left">
            {([
              ['replace', 'Replace', 'Delete current data, then use the backup'],
              ['merge', 'Merge', 'Keep current data and add missing records'],
            ] as const).map(([k, label, sub]) => (
              <button key={k} type="button" onClick={() => setMode(k)} className={cx('flex w-full items-center gap-3 rounded-[16px] border p-3 text-left', mode === k ? 'border-primary bg-primary-soft/40' : 'border-line')}>
                <span className={cx('grid h-5 w-5 place-items-center rounded-full border-2', mode === k ? 'border-primary' : 'border-ink-3')}>{mode === k && <span className="h-2.5 w-2.5 rounded-full bg-primary" />}</span>
                <span className="min-w-0 flex-1"><span className="block text-[13.5px] font-medium">{label}</span><span className="block text-[11.5px] text-ink-3">{sub}</span></span>
              </button>
            ))}
          </div>
          <p className="mt-2 text-left text-[11.5px] text-ink-3">Make a fresh backup first if you are unsure.</p>
        </>
      )}
    </Dialog>
  )
}

/* ---------------- sample catalogue ---------------- */
const DEMO_IDS = ['chicken', 'milk', 'tomato', 'fish', 'bread', 'egg']

function Samples() {
  const { s, set, nav } = useApp()
  const demo = s.products.filter((p) => DEMO_IDS.includes(p.id))
  const clearSamples = () => {
    set((x) => ({
      ...x,
      products: x.products.filter((p) => !DEMO_IDS.includes(p.id)),
      bills: x.bills.filter((b) => !b.demo),
      sampleMode: false,
    }))
    nav.toast('Sample items and demo bills cleared')
  }
  const explore = () => {
    set((x) => ({ ...x, sampleMode: true, products: SAMPLE_PRODUCTS, bills: SAMPLE_BILLS, stack: [], tab: 'billing', tutorial: 'qty' }))
  }
  const real = () => {
    const keep = s.keepSamples
    set((x) => ({
      ...x,
      products: keep ? x.products : x.products.filter((p) => !DEMO_IDS.includes(p.id)),
      bills: x.bills.filter((b) => !b.demo),
      sampleMode: false,
      stack: [],
      tab: 'billing',
    }))
    nav.toast(keep ? 'Real billing started · sample products kept' : 'Real billing started · sample products cleared')
  }
  return (
    <div className="absolute inset-0 flex flex-col bg-bg">
      <div className="shrink-0 pt-[42px]">
        <TopBar title="Sample catalogue" sub="Try URbill before you add real items" onBack={nav.pop} />
      </div>
      <div className="no-scrollbar min-h-0 flex-1 space-y-4 overflow-y-auto px-4 pt-4 pb-5">
        <div className="rounded-[26px] bg-primary-soft p-4 text-on-primary-soft">
          <div className="flex items-center gap-2">
            <Sparkles size={18} />
            <p className="text-[14px] font-medium">Six example products are ready</p>
          </div>
          <p className="mt-1 text-[12.5px] leading-snug opacity-80">Use them to try billing, quantities, discounts, receipts and reports. Demo bills are always labelled.</p>
        </div>
        <div className="rounded-[24px] bg-surface p-2 shadow-e1">
          {demo.map((p) => (
            <div key={p.id} className="flex items-center gap-3 border-b border-line/60 px-2 py-2.5 last:border-0">
              <span className="grid h-10 w-10 place-items-center rounded-full bg-surface-2 text-[20px]">{p.visual.kind === 'emoji' ? p.visual.value : '🛍️'}</span>
              <span className="min-w-0 flex-1">
                <span className="block text-[14px] font-medium">{p.name}</span>
                <span className="tnum block text-[12px] text-ink-3">{inr(p.price)}{unitSuffix(p.unit, p.customUnit)}</span>
              </span>
              <span className="rounded-full bg-surface-2 px-2 py-0.5 text-[10px] font-semibold text-ink-3">Sample</span>
            </div>
          ))}
        </div>
        <div className="flex items-start gap-3 rounded-[20px] bg-surface p-3.5 shadow-e1">
          <div className="flex-1">
            <p className="text-[13.5px] font-medium">Keep sample products</p>
            <p className="text-[11.5px] leading-snug text-ink-3">Turn off to remove them when you start real billing. You can clear them later in Settings → Data & Storage.</p>
          </div>
          <Toggle on={s.keepSamples} onChange={(v) => set((x) => ({ ...x, keepSamples: v }))} label="Keep sample products" />
        </div>
        <Btn variant="outline" full icon={Trash2} onClick={clearSamples}>Clear Sample Items</Btn>
        <p className="px-1 text-[11.5px] leading-snug text-ink-3">A demonstration bill has a <b className="text-ink">Demo</b> label in History and in statistics. Real bills never show it.</p>
      </div>
      <div className="shrink-0 space-y-2 border-t border-line/60 px-4 pt-3 pb-8">
        <Btn size="lg" full icon={Sparkles} onClick={explore}>Explore Demo</Btn>
        <Btn size="lg" full variant="outline" trailing={ArrowRight} onClick={real}>Start Real Billing</Btn>
      </div>
    </div>
  )
}

export const screens = { splash: Splash, welcome: Welcome, setup: Setup, restore: Restore, samples: Samples }
export const sheets = { logoPick: LogoPick }
export const dialogs = { restoreConfirm: RestoreConfirm }
