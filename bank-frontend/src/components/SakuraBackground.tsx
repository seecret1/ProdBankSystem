import { useMemo } from 'react'

interface SakuraBackgroundProps {
  variant: 'purple' | 'silver'
  density?: number
}

interface Petal {
  id: number
  left: string
  delay: string
  duration: string
  size: number
  drift: number
  sway: number
}

function createPetals(count: number): Petal[] {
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
  const petals = useMemo(() => createPetals(density), [density])
  const color = variant === 'purple' ? '#e4b8ff' : '#e8eaf1'
  const center = variant === 'purple' ? '#fff6ff' : '#9ea3b0'

  return (
    <div className="sakura-bg" style={{ color }} aria-hidden="true">
      {petals.map((petal) => (
        <div
          key={petal.id}
          className="sakura-petal"
          style={{
            left: petal.left,
            animationDelay: petal.delay,
            animationDuration: petal.duration,
            width: petal.size,
            height: petal.size,
            ['--drift' as string]: `${petal.drift}px`,
            ['--sway' as string]: `${petal.sway}px`,
          }}
        >
          <svg viewBox="0 0 32 32">
            {[0, 72, 144, 216, 288].map((angle) => (
              <ellipse
                key={angle}
                cx="16"
                cy="9"
                rx="5.2"
                ry="9"
                fill="currentColor"
                transform={`rotate(${angle} 16 16)`}
              />
            ))}
            <circle cx="16" cy="16" r="3.2" fill={center} />
          </svg>
        </div>
      ))}
    </div>
  )
}
