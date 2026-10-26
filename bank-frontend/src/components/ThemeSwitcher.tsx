import { useEffect, useRef } from 'react'
import { useTheme } from '../context/ThemeContext'
import type { Theme } from '../context/ThemeContext'

export default function ThemeSwitcher() {
  const { theme, setTheme } = useTheme()
  const timerRef = useRef<number | undefined>(undefined)

  useEffect(() => () => {
    if (timerRef.current !== undefined) window.clearTimeout(timerRef.current)
    document.documentElement.classList.remove('theme-transitioning')
  }, [])

  const changeTheme = (nextTheme: Theme) => {
    if (nextTheme === theme) return
    const root = document.documentElement
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      setTheme(nextTheme)
      return
    }

    if (timerRef.current !== undefined) window.clearTimeout(timerRef.current)
    root.classList.remove('theme-transitioning')
    void root.offsetWidth
    root.classList.add('theme-transitioning')
    window.requestAnimationFrame(() => setTheme(nextTheme))
    timerRef.current = window.setTimeout(() => root.classList.remove('theme-transitioning'), 850)
  }

  return <>
    <div className="theme-transition-wave" aria-hidden="true" />
    <div className="theme-switcher" data-theme={theme} role="group" aria-label="Стиль сайта">
      <button type="button" aria-pressed={theme === 'mono'} onClick={() => changeTheme('mono')}>Чёрно-белый</button>
      <button type="button" aria-pressed={theme === 'color'} onClick={() => changeTheme('color')}>Цветной</button>
    </div>
  </>
}
