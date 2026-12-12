import { ArrowRight, Ban, Gauge, Hand, Palette, ShieldCheck, WifiOff } from 'lucide-react'
import { PRESETS, presetById } from '../proto/presets'
import { PresetPhone } from './Gallery'
import { PAGES } from './pages'

export default function Overview({ go }: { go: (page: string) => void }) {
  const required = PRESETS.filter((p) => p.n).length
  return (
    <div className="space-y-10">
      <section className="grid items-center gap-10 rounded-[36px] bg-[#E0EDC9] p-8 lg:grid-cols-[1fr_auto] lg:p-12">
        <div>
          <p className="font-mono text-[12px] font-semibold tracking-wider text-[#246B50]">URBILL BY SNSR · ANDROID · KOTLIN · JETPACK COMPOSE</p>
          <h1 className="mt-3 text-[44px] leading-[1.05] font-bold tracking-[-0.035em] text-[#202420] lg:text-[56px]">
            URbill
            <span className="block text-[#246B50]">Offline-first billing & POS</span>
          </h1>
          <p className="mt-5 max-w-xl text-[17px] leading-relaxed text-[#3c443b]">
            A billing app for Indian grocery shops, chicken and fish stalls, bakeries and wholesale stores. Once set up, it carries each store's own name and logo. <b>Simple by default. Advanced when needed. Fast in everyday use.</b> Optional Barcode Billing adds a centre scanner when switched on.
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <button type="button" onClick={() => go('15')} className="flex h-12 items-center gap-2 rounded-full bg-[#246B50] px-6 text-[15px] font-semibold text-white hover:brightness-110">
              Open interactive prototype <ArrowRight size={18} />
            </button>
            <button type="button" onClick={() => go('02')} className="flex h-12 items-center gap-2 rounded-full bg-white px-6 text-[15px] font-semibold text-[#202420]">
              Components
            </button>
          </div>
          <div className="mt-9 grid max-w-xl grid-cols-4 gap-4">
            {[
              [String(PRESETS.length), 'screens & states'],
              [String(required), 'required screens'],
              ['15', 'connected flows'],
              ['2', 'themes · 3 languages'],
            ].map(([v, l]) => (
              <div key={l}>
                <p className="text-[28px] font-bold tracking-[-0.02em] text-[#202420]">{v}</p>
                <p className="text-[12px] leading-tight text-[#555d54]">{l}</p>
              </div>
            ))}
          </div>
        </div>
        <div className="flex gap-4">
          <PresetPhone preset={presetById('billing')} scale={0.5} />
          <div className="hidden pt-10 sm:block">
            <PresetPhone preset={presetById('nav-on')} scale={0.5} />
          </div>
        </div>
      </section>

      <section className="grid gap-4 md:grid-cols-3">
        {[
          [Gauge, 'Billing speed first', 'Fixed-price items add in one tap. Weighted items open one compact sheet. The bill bar is always one tap from checkout.'],
          [Hand, 'One-handed & compact', 'Primary actions live in the bottom half. 48 dp targets. The two-column grid shows about 14 products without scrolling.'],
          [Palette, 'Feels like their own app', 'Store name, logo, accent and pill colours personalise the app. URbill by SNSR and the developer credit stay in About.'],
          [WifiOff, 'Offline-first', 'Billing, history, sales and receipts never need internet. Online images and update checks are optional extras.'],
          [ShieldCheck, 'Honest payments', 'UPI is confirmed manually. No fake detection. Credit is clearly unpaid. QR is hidden until asked for.'],
          [Ban, 'Nothing compulsory', 'No login, ads, subscriptions or cloud. Advanced pricing, customer details, QR and online images are all optional.'],
        ].map(([I, t, d]) => {
          const Icon = I as typeof Gauge
          return (
            <div key={t as string} className="rounded-[26px] bg-white p-5">
              <span className="grid h-11 w-11 place-items-center rounded-full bg-[#E0EDC9] text-[#246B50]">
                <Icon size={20} />
              </span>
              <h3 className="mt-3 text-[16px] font-bold">{t as string}</h3>
              <p className="mt-1 text-[13.5px] leading-relaxed text-[#555d54]">{d as string}</p>
            </div>
          )
        })}
      </section>

      <section>
        <h2 className="mb-4 text-[20px] font-bold tracking-[-0.01em]">File pages</h2>
        <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
          {PAGES.filter((p) => p.n !== '00').map((p) => (
            <button key={p.n} type="button" onClick={() => go(p.n)} className="flex items-center gap-3 rounded-[20px] bg-white p-4 text-left hover:bg-[#f1f3ee]">
              <span className="font-mono text-[12px] font-bold text-[#246B50]">{p.n}</span>
              <span className="flex-1 text-[14px] font-semibold">{p.title}</span>
              <ArrowRight size={16} className="text-[#7d857b]" />
            </button>
          ))}
        </div>
      </section>
    </div>
  )
}
