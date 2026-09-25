import { useMemo } from 'react'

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

  return (
    <div className="sakura-bg" style={{ color }} aria-hidden="true">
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
  )
}
