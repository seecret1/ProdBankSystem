import { useTheme } from '../context/ThemeContext'

export default function SakuraArtwork({ className, alt = '', hero = false, alwaysColor = false }: { className?: string; alt?: string; hero?: boolean; alwaysColor?: boolean }) {
  const { theme } = useTheme()
  const useSoftArtwork = (theme === 'light' || theme === 'glass') && !alwaysColor
  const src = hero || useSoftArtwork ? '/aster-sakura-color.png' : '/aster-finance-sakura.png'
  return <img className={`sakura-artwork ${className ?? ''}${hero ? ' sakura-artwork-mirrored' : ''}`} src={src} alt={alt} aria-hidden={alt ? undefined : true} />
}
