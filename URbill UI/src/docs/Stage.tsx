import { useMemo, useState, type ReactNode } from 'react'
import { AppCtx, type AppState, baseState } from '../proto/state'
import { cx } from '../proto/ui'

/** Provides app context + theme scope for static component previews. */
export function Stage({ children, dark, className, state }: { children: ReactNode; dark?: boolean; className?: string; state?: Partial<AppState> }) {
  const [s, set] = useState<AppState>(() => ({ ...baseState(), ...state }))
  const ctx = useMemo(() => ({ s, set, interactive: false }), [s])
  return (
    <AppCtx.Provider value={ctx}>
      <div className={cx(dark ? 'theme-dark' : 'theme-light', 'bg-bg font-sans text-ink', className)}>{children}</div>
    </AppCtx.Provider>
  )
}

export function Spec({ title, sub, children, className }: { title: string; sub?: ReactNode; children: ReactNode; className?: string }) {
  return (
    <section className={cx('rounded-[28px] border border-black/[0.06] bg-white p-6', className)}>
      <div className="mb-5">
        <h3 className="text-[17px] font-bold tracking-[-0.01em] text-[#202420]">{title}</h3>
        {sub && <p className="mt-1 max-w-3xl text-[13.5px] leading-relaxed text-[#5b635a]">{sub}</p>}
      </div>
      {children}
    </section>
  )
}

export function Label({ children }: { children: ReactNode }) {
  return <p className="mb-2 font-mono text-[11px] font-semibold tracking-wide text-[#7d857b] uppercase">{children}</p>
}

export function PageHead({ n, title, sub }: { n: string; title: string; sub: ReactNode }) {
  return (
    <header className="mb-8">
      <p className="font-mono text-[12px] font-semibold tracking-wider text-[#246B50]">PAGE {n}</p>
      <h1 className="mt-1 text-[34px] leading-tight font-bold tracking-[-0.03em] text-[#202420]">{title}</h1>
      <p className="mt-2 max-w-3xl text-[15px] leading-relaxed text-[#555d54]">{sub}</p>
    </header>
  )
}
