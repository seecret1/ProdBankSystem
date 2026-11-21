import { Palette } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useTheme } from '../context/ThemeContext'
import type { Theme } from '../context/ThemeContext'

export default function ThemeSwitcher() {
  const { theme, setTheme } = useTheme()
  const timerRef = useRef<number | undefined>(undefined)
  const [isOpen, setIsOpen] = useState(false)

  useEffect(() => () => {
    if (timerRef.current !== undefined) window.clearTimeout(timerRef.current)
    document.documentElement.classList.remove('theme-transitioning')
  }, [])

  const changeTheme = (nextTheme: Theme) => {
    setIsOpen(false)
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
    <div
      className={`theme-picker${isOpen ? ' is-open' : ''}`}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setIsOpen(false)
      }}
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          setIsOpen(false)
          event.currentTarget.querySelector<HTMLButtonElement>('.theme-picker-trigger')?.focus()
        }
      }}
    >
      <div className="theme-switcher" id="theme-options" data-theme={theme} role="group" aria-label="Стиль сайта">
        <button type="button" aria-pressed={theme === 'color'} onClick={() => changeTheme('color')}>
          <span className="theme-swatch theme-swatch--color" aria-hidden="true" />
          Цветной
        </button>
        <button type="button" aria-pressed={theme === 'dark'} onClick={() => changeTheme('dark')}>
          <span className="theme-swatch theme-swatch--dark" aria-hidden="true" />
          Тёмный
        </button>
        <button type="button" aria-pressed={theme === 'light'} onClick={() => changeTheme('light')}>
          <span className="theme-swatch theme-swatch--light" aria-hidden="true" />
          Светлый
        </button>
        <button type="button" aria-pressed={theme === 'glass'} onClick={() => changeTheme('glass')}>
          <span className="theme-swatch theme-swatch--glass" aria-hidden="true" />
          Liquid Glass
        </button>
      </div>
      <button
        type="button"
        className="theme-picker-trigger"
        aria-label="Выбрать тему"
        aria-controls="theme-options"
        aria-expanded={isOpen}
        onClick={() => setIsOpen((current) => !current)}
      >
        <Palette size={21} aria-hidden="true" />
      </button>
      <span className="theme-picker-tooltip" role="tooltip">Нажмите, чтобы сменить тему</span>
    </div>
  </>
}
