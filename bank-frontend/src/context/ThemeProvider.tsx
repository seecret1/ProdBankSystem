import { useState, type ReactNode } from 'react'
import { ThemeContext, type Theme } from './ThemeContext'

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [theme, updateTheme] = useState<Theme>(() => document.documentElement.dataset.style === 'color' ? 'color' : 'mono')
  const setTheme = (value: Theme) => {
    updateTheme(value)
    document.documentElement.dataset.style = value
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', value === 'mono' ? '#080808' : '#170b2c')
    try { localStorage.setItem('aster-bank:style', value) } catch { /* Theme works without storage. */ }
  }
  return <ThemeContext.Provider value={{ theme, setTheme }}>{children}</ThemeContext.Provider>
}

