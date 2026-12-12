import { useEffect, useState } from 'react'
import { Menu, X } from 'lucide-react'
import { PAGES } from './docs/pages'
import { PageHead } from './docs/Stage'
import { GalleryPage } from './docs/Gallery'
import { DARK_IDS } from './proto/presets'
import Overview from './docs/Overview'
import Foundations from './docs/Foundations'
import Components from './docs/Components'
import Prototype from './docs/Prototype'
import Handoff from './docs/Handoff'
import { StoreLogo, cx } from './proto/ui'

export default function App() {
  const [page, setPage] = useState(() => (location.hash.slice(1) && PAGES.some((p) => p.n === location.hash.slice(1)) ? location.hash.slice(1) : '15'))
  const [jump, setJump] = useState<string | null>(null)
  const [menu, setMenu] = useState(false)
  useEffect(() => {
    history.replaceState(null, '', `#${page}`)
    document.title = `${page} — ${PAGES.find((p) => p.n === page)?.title} · URbill by SNSR`
    document.getElementById('main')?.scrollTo({ top: 0 })
  }, [page])
  const go = (n: string) => {
    setPage(n)
    setMenu(false)
  }
  const openInProto = (id: string) => {
    setJump(id)
    go('15')
  }
  const meta = PAGES.find((p) => p.n === page)!

  return (
    <div className="flex h-screen overflow-hidden bg-[#eceee8] text-[#202420]">
      <aside className={cx('fixed inset-y-0 left-0 z-50 w-[260px] shrink-0 flex-col border-r border-black/[0.06] bg-[#f7f8f5] lg:static lg:flex', menu ? 'flex' : 'hidden')}>
        <div className="flex items-center gap-3 px-5 pt-6 pb-5">
          <StoreLogo v={null} size={36} />
          <div className="min-w-0 flex-1">
            <p className="truncate text-[15px] font-bold tracking-[-0.01em]">URbill</p>
            <p className="text-[11.5px] text-[#7d857b]">by SNSR · Android POS design file</p>
          </div>
          <button type="button" className="lg:hidden" onClick={() => setMenu(false)} aria-label="Close menu">
            <X size={20} />
          </button>
        </div>
        <nav className="no-scrollbar flex-1 overflow-y-auto px-3 pb-6">
          <p className="px-3 pb-2 font-mono text-[10.5px] font-semibold tracking-wider text-[#7d857b] uppercase">Pages</p>
          {PAGES.map((p) => (
            <button
              key={p.n}
              type="button"
              onClick={() => go(p.n)}
              className={cx('flex h-9 w-full items-center gap-2.5 rounded-full px-3 text-left text-[13px] transition-colors', page === p.n ? 'bg-[#202420] font-semibold text-white' : 'text-[#3c443b] hover:bg-black/[0.04]')}
            >
              <span className={cx('font-mono text-[11px]', page === p.n ? 'text-[#8BD5B0]' : 'text-[#9aa198]')}>{p.n}</span>
              <span className="truncate">{p.title}</span>
            </button>
          ))}
        </nav>
        <div className="border-t border-black/[0.06] px-5 py-4 text-[11.5px] leading-snug text-[#7d857b]">
          URbill by SNSR · Sabarinadh S R
          <a href="https://github.com/itzSNSR" target="_blank" rel="noreferrer" className="block font-semibold text-[#246B50] hover:underline">
            github.com/itzSNSR
          </a>
        </div>
      </aside>
      {menu && <button type="button" aria-label="Close menu" className="fixed inset-0 z-40 bg-black/30 lg:hidden" onClick={() => setMenu(false)} />}

      <main id="main" className="min-w-0 flex-1 overflow-y-auto">
        <div className="sticky top-0 z-30 flex items-center gap-3 border-b border-black/[0.06] bg-[#eceee8]/90 px-4 py-3 backdrop-blur lg:hidden">
          <button type="button" onClick={() => setMenu(true)} aria-label="Open pages" className="grid h-10 w-10 place-items-center rounded-full bg-white">
            <Menu size={18} />
          </button>
          <span className="font-mono text-[12px] font-bold text-[#246B50]">{page}</span>
          <span className="truncate text-[14px] font-semibold">{meta.title}</span>
        </div>
        <div className="mx-auto max-w-[1440px] px-5 py-8 lg:px-10 lg:py-10">
          {page !== '00' && <PageHead n={page} title={meta.title} sub={meta.sub} />}
          {page === '00' && <Overview go={go} />}
          {page === '01' && <Foundations />}
          {page === '02' && <Components />}
          {meta.gallery && <GalleryPage key={page} page={meta.gallery} onOpen={openInProto} />}
          {page === '13' && <GalleryPage key="dark" ids={DARK_IDS} forceDark onOpen={openInProto} />}
          {page === '15' && <Prototype startId={jump} />}
          {page === '16' && <Handoff />}
        </div>
      </main>
    </div>
  )
}
