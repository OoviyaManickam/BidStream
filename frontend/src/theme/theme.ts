export type Theme = 'dark' | 'light'
export const THEME_KEY = 'bidstream-theme'

export function resolveInitialTheme(stored: string | null, _systemPrefersDark: boolean): Theme {
  if (stored === 'light' || stored === 'dark') return stored
  return 'dark' // product default
}
