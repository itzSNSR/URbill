import { useMemo, useState } from 'react'
import { Moon, Sun } from 'lucide-react'
import PhoneApp from '../proto/PhoneApp'
import { PRESETS, type PageId, type Preset } from '../proto/presets'
import { cx } from '../proto/ui'

export function PresetPhone({ preset, dark, scale = 0.56, onOpen }: { preset: Preset; dark?: boolean; scale?: number; onOpen?: (id: string) => void }) {
  const initial = useMemo(() => ({ ...preset.make(), theme: dark ? ('dark' as const) : ('light' as const) }), [preset, dark])
  return (
    <figure className="flex flex-col" style={{ width: 413 * scale }}>
      <PhoneApp initial={initial} scale={scale} interactive={false} />
      <figcaption className="mt-3 px-1">
        <div className="flex items-baseline gap-2">
          {preset.n && <span className="font-mono text-[11px] font-bold text-[#246B50]">#{String(preset.n).padStart(2, '0')}</span>}
          {preset.b && <span className="rounded-full bg-[#D6E8FF] px-1.5 font-mono text-[10.5px] font-bold text-[#2a5ea8]">B{String(preset.b).padStart(2, '0')}</span>}
          {!preset.n && !preset.b && <span className="font-mono text-[11px] font-bold text-[#7d857b]">STATE</span>}
          <span className="text-[13.5px] leading-snug font-semibold text-[#202420]">{preset.title}</span>
        </div>
        {preset.note && <p className="mt-1 text-[12px] leading-snug text-[#5b635a]">{preset.note}</p>}
        {onOpen && (
          <button type="button" onClick={() => onOpen(preset.id)} className="mt-1.5 text-[12px] font-semibold text-[#246B50] hover:underline">
            Open in prototype →
          </button>
        )}
      </figcaption>
    </figure>
  )
}

export function GalleryPage({ page, ids, forceDark, onOpen }: { page?: PageId; ids?: string[]; forceDark?: boolean; onOpen: (id: string) => void }) {
  const [dark, setDark] = useState(!!forceDark)
  const list = ids ? ids.map((id) => PRESETS.find((p) => p.id === id)!).filter(Boolean) : PRESETS.filter((p) => p.page === page)
  return (
    <div>
      {!forceDark && (
        <div className="mb-6 flex items-center gap-3">
          <div className="flex rounded-full bg-white p-1 shadow-sm ring-1 ring-black/5">
            {[false, true].map((d) => (
              <button key={String(d)} type="button" onClick={() => setDark(d)} className={cx('flex h-9 items-center gap-1.5 rounded-full px-4 text-[13px] font-semibold', dark === d ? 'bg-[#202420] text-white' : 'text-[#555d54]')}>
                {d ? <Moon size={14} /> : <Sun size={14} />} {d ? 'Dark' : 'Light'}
              </button>
            ))}
          </div>
          <span className="text-[13px] text-[#7d857b]">{list.length} frames · each is a live, clickable instance</span>
        </div>
      )}
      <div className="flex flex-wrap gap-x-7 gap-y-10">
        {list.map((p) => (
          <PresetPhone key={p.id + String(dark)} preset={p} dark={dark} onOpen={onOpen} />
        ))}
      </div>
    </div>
  )
}
