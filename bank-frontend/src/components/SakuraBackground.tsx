import { useEffect, useMemo, useState } from 'react'
import { Leaf, Pause, Play } from 'lucide-react'

const LEAVES_PREFERENCE_KEY = 'aster-bank:falling-leaves'

interface SakuraBackgroundProps {
  variant: 'purple' | 'silver'
  density?: number
}

interface Leaf {
  id: number
  left: string
  delay: string
  duration: string
  size: number
  drift: number
  sway: number
}

function createLeaves(count: number): Leaf[] {
  return Array.from({ length: count }, (_, id) => ({
    id,
    left: `${Math.random() * 100}%`,
    delay: `${-(Math.random() * 16)}s`,
    duration: `${11 + Math.random() * 10}s`,
    size: 18 + Math.random() * 22,
    drift: 40 + Math.random() * 80,
    sway: 12 + Math.random() * 28,
  }))
}

export default function SakuraBackground({ variant, density = 32 }: SakuraBackgroundProps) {
  const leaves = useMemo(() => createLeaves(density), [density])
  const color = variant === 'purple' ? '#e4b8ff' : '#e8eaf1'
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
        className={`sakura-bg${leavesEnabled ? '' : ' sakura-bg--disabled'}`}
        style={{ color }}
        aria-hidden="true"
      >
        {leaves.map((leaf) => (
          <div
            key={leaf.id}
            className="sakura-leaf"
            style={{
              left: leaf.left,
              animationDelay: leaf.delay,
              animationDuration: leaf.duration,
              width: leaf.size,
              height: leaf.size,
              ['--drift' as string]: `${leaf.drift}px`,
              ['--sway' as string]: `${leaf.sway}px`,
            }}
          >
            <svg viewBox="0 0 32 32">
              <path d="M4 25 C5 12 13 4 27 5 C27 18 20 27 7 27 Z" fill="currentColor" />
              <path d="M7 26 C13 20 18 14 26 7" fill="none" stroke="rgba(40, 41, 45, 0.42)" strokeWidth="1.4" />
            </svg>
          </div>
        ))}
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
