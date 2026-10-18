import { useEffect, useMemo, useRef, useState } from 'react'
import { Leaf, Pause, Play } from 'lucide-react'
import { useTheme } from '../context/ThemeContext'

const LEAVES_PREFERENCE_KEY = 'aster-bank:falling-leaves'

interface SakuraBackgroundProps {
  variant: 'purple' | 'silver'
  density?: number
  source?: 'canopy' | 'top'
}

interface Leaf {
  id: number
  left: string
  top: string
  delay: string
  duration: string
  size: number
  destination: number
  sway: number
}

function createLeaves(count: number, source: 'canopy' | 'top'): Leaf[] {
  return Array.from({ length: count }, (_, id) => ({
    id,
    left: source === 'top' ? `${(id + Math.random()) / count * 100}%` : `${18 + Math.random() * 67}%`,
    top: source === 'top' ? '-30px' : `${12 + Math.random() * 35}%`,
    delay: `${-(Math.random() * 30)}s`,
    duration: `${18 + Math.random() * 12}s`,
    size: 14 + Math.random() * 16,
    destination: id % 3 === 0 ? 0.42 + Math.random() * 0.06 : 0.48 + Math.random() * 0.22,
    sway: 12 + Math.random() * 28,
  }))
}

export default function SakuraBackground({ variant, density = 32, source = 'canopy' }: SakuraBackgroundProps) {
  const leaves = useMemo(() => createLeaves(density * 3, source), [density, source])
  const { theme } = useTheme()
  const layerRef = useRef<HTMLDivElement>(null)
  const [treeBounds, setTreeBounds] = useState<{ left: number; top: number; width: number; height: number; screenWidth: number; screenBottom: number } | null>(null)
  useEffect(() => {
    const layer = layerRef.current
    const tree = layer?.parentElement?.querySelector<HTMLImageElement>('.sakura-artwork')
    if (!layer || (source === 'canopy' && !tree)) return
    const measure = () => {
      if (source === 'top') {
        const rect = layer.getBoundingClientRect()
        setTreeBounds({ left: 0, top: 0, width: rect.width, height: rect.height, screenWidth: rect.width, screenBottom: rect.height })
        return
      }
      if (!tree?.naturalWidth) return
      const rect = tree.getBoundingClientRect()
      const parent = layer.getBoundingClientRect()
      const ratio = Math.min(rect.width / tree.naturalWidth, rect.height / tree.naturalHeight)
      const width = tree.naturalWidth * ratio
      const height = tree.naturalHeight * ratio
      setTreeBounds({ left: rect.right - parent.left - width, top: rect.top - parent.top + (rect.height - height) / 2, width, height,
        screenWidth: document.documentElement.clientWidth,
        screenBottom: window.innerHeight - parent.top,
      })
    }
    const observer = new ResizeObserver(measure)
    if (tree) observer.observe(tree)
    observer.observe(layer)
    tree?.addEventListener('load', measure)
    window.addEventListener('resize', measure)
    measure()
    return () => { observer.disconnect(); tree?.removeEventListener('load', measure); window.removeEventListener('resize', measure) }
  }, [theme, source])
  const color = variant === 'purple' ? '#bcbcbc' : '#e8e8e8'
  const [leavesEnabled, setLeavesEnabled] = useState(() => {
    try {
      return window.localStorage.getItem(LEAVES_PREFERENCE_KEY) !== 'off'
    } catch {
      return true
    }
  })

  useEffect(() => {
    try {
      window.localStorage.setItem(LEAVES_PREFERENCE_KEY, leavesEnabled ? 'on' : 'off')
    } catch {
      // The animation still works when storage is unavailable.
    }
  }, [leavesEnabled])

  return (
    <>
      <div
        ref={layerRef}
        className={`sakura-bg${leavesEnabled ? '' : ' sakura-bg--disabled'}`}
        style={{ color }}
        aria-hidden="true"
      >
        {treeBounds && <div className="sakura-emitter" style={{ left: treeBounds.left, top: treeBounds.top, width: treeBounds.width, height: treeBounds.height }}>
        {leaves.map((leaf) => (
          <div
            key={leaf.id}
            className="sakura-leaf"
            style={{
              left: leaf.left,
              top: leaf.top,
              animationDelay: leaf.delay,
              animationDuration: leaf.duration,
              width: leaf.size,
              height: leaf.size,
              ['--drift' as string]: `${source === 'top' ? (leaf.id % 2 === 0 ? 1 : -1) * leaf.sway : treeBounds.screenWidth * leaf.destination - treeBounds.left - treeBounds.width * parseFloat(leaf.left) / 100}px`,
              ['--fall-distance' as string]: `${source === 'top' ? treeBounds.height + 60 : Math.max(320, treeBounds.screenBottom - treeBounds.top - treeBounds.height * parseFloat(leaf.top) / 100 + 60)}px`,
              ['--sway' as string]: `${leaf.sway}px`,
            }}
          >
            <svg viewBox="0 0 32 32">
              <path d="M4 25 C5 12 13 4 27 5 C27 18 20 27 7 27 Z" fill="currentColor" />
              <path d="M7 26 C13 20 18 14 26 7" fill="none" stroke="rgba(41, 41, 41, 0.42)" strokeWidth="1.4" />
            </svg>
          </div>
        ))}
        </div>}
      </div>
      <button
        className="sakura-toggle"
        type="button"
        aria-pressed={!leavesEnabled}
        aria-label={leavesEnabled ? 'Выключить анимацию листьев' : 'Включить анимацию листьев'}
        title={leavesEnabled ? 'Выключить анимацию листьев' : 'Включить анимацию листьев'}
        onClick={() => setLeavesEnabled((enabled) => !enabled)}
      >
        <Leaf size={16} aria-hidden="true" />
        <span>Анимация</span>
        {leavesEnabled ? <Pause size={14} aria-hidden="true" /> : <Play size={14} aria-hidden="true" />}
      </button>
    </>
  )
}
