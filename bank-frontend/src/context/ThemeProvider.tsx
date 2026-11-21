import { useState, type ReactNode } from 'react'
import { ThemeContext, type Theme } from './ThemeContext'

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [theme, updateTheme] = useState<Theme>(() => {
    const style = document.documentElement.dataset.style
    return style === 'color' || style === 'light' || style === 'glass' ? style : 'dark'
  })
  const setTheme = (value: Theme) => {
    updateTheme(value)
    document.documentElement.dataset.style = value
    document.documentElement.dataset.bsTheme = value === 'light' ? 'light' : 'dark'
    const themeColors: Record<Theme, string> = {
      dark: '#101211',
      light: '#f3f0e9',
      color: '#151922',
      glass: '#111a22',
    }
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', themeColors[value])
    try { localStorage.setItem('aster-bank:style', value) } catch { /* Theme works without storage. */ }
  }
  return <ThemeContext.Provider value={{ theme, setTheme }}>{children}</ThemeContext.Provider>
}

