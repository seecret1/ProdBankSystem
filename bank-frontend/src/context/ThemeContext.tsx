import { createContext, useContext } from 'react'
export type Theme = 'mono' | 'color'
export const ThemeContext = createContext<{ theme: Theme; setTheme: (theme: Theme) => void }>({ theme: 'mono', setTheme: () => {} })
export function useTheme() { return useContext(ThemeContext) }
