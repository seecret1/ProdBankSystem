import { useTheme } from '../context/ThemeContext'

export default function SakuraArtwork({ className, alt = '', hero = false, alwaysColor = false }: { className?: string; alt?: string; hero?: boolean; alwaysColor?: boolean }) {
  const { theme } = useTheme()
  const monochrome = theme === 'mono' && !alwaysColor
  const src = monochrome ? '/aster-sakura-monochrome.png' : hero ? '/aster-sakura-color.png' : '/aster-finance-sakura.png'
  return <img className={`sakura-artwork ${className ?? ''}${monochrome || hero ? ' sakura-artwork-mirrored' : ''}`} src={src} alt={alt} aria-hidden={alt ? undefined : true} />
}
