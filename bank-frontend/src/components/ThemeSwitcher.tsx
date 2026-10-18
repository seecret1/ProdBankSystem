import { useTheme } from '../context/ThemeContext'

export default function ThemeSwitcher() {
  const { theme, setTheme } = useTheme()
  return <div className="theme-switcher" role="group" aria-label="Стиль сайта">
    <button type="button" aria-pressed={theme === 'mono'} onClick={() => setTheme('mono')}>Чёрно-белый</button>
    <button type="button" aria-pressed={theme === 'color'} onClick={() => setTheme('color')}>Цветной</button>
  </div>
}
