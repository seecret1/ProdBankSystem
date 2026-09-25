const blossoms = [
  [76, 150, 1.1],
  [117, 112, 0.85],
  [158, 92, 1.15],
  [202, 125, 0.9],
  [244, 82, 1.2],
  [291, 112, 0.82],
  [334, 72, 1.12],
  [384, 103, 0.92],
  [421, 151, 1.16],
  [362, 165, 0.78],
  [302, 174, 1.08],
  [249, 157, 0.72],
  [184, 176, 0.95],
  [130, 201, 0.8],
  [54, 218, 0.9],
  [102, 255, 0.7],
  [166, 230, 1.05],
  [226, 217, 0.8],
  [283, 232, 1.12],
  [345, 220, 0.76],
  [401, 243, 0.98],
  [449, 208, 0.73],
] as const

export default function SakuraTree() {
  return (
    <svg
      className="sakura-tree"
      viewBox="0 0 500 610"
      role="img"
      aria-label="Белая сакура"
    >
      <defs>
        <filter id="sakura-glow" x="-40%" y="-40%" width="180%" height="180%">
          <feGaussianBlur stdDeviation="3" result="blur" />
          <feMerge>
            <feMergeNode in="blur" />
            <feMergeNode in="SourceGraphic" />
          </feMerge>
        </filter>
        <g id="sakura-blossom">
          {[0, 72, 144, 216, 288].map((angle) => (
            <ellipse
              key={angle}
              cx="0"
              cy="-8"
              rx="5.8"
              ry="9"
              transform={`rotate(${angle})`}
            />
          ))}
          <circle r="3" className="sakura-tree__center" />
        </g>
      </defs>

      <g className="sakura-tree__branches">
        <path d="M241 575 C225 502 229 437 250 374 C270 316 267 263 247 212" />
        <path d="M250 374 C203 326 164 283 124 216" />
        <path d="M226 439 C191 402 168 366 154 326" />
        <path d="M257 349 C304 311 345 267 382 205" />
        <path d="M261 295 C308 258 353 215 405 151" />
        <path d="M247 212 C213 174 179 142 138 112" />
        <path d="M249 214 C276 169 311 126 347 82" />
        <path d="M124 216 C95 196 75 177 60 151" />
        <path d="M382 205 C414 196 442 179 460 151" />
        <path d="M154 326 C124 306 99 282 83 251" />
      </g>

      <g className="sakura-tree__blossoms" filter="url(#sakura-glow)">
        {blossoms.map(([x, y, scale]) => (
          <use key={`${x}-${y}`} href="#sakura-blossom" transform={`translate(${x} ${y}) scale(${scale})`} />
        ))}
      </g>

      <path className="sakura-tree__ground" d="M112 577 C207 557 315 558 407 579" />
    </svg>
  )
}
