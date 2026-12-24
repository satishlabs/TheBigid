const THEME_KEY = 'bigid.theme'

export type Theme = 'light' | 'dark'

export function readTheme(): Theme {
  try {
    return localStorage.getItem(THEME_KEY) === 'dark' ? 'dark' : 'light'
  } catch {
    return 'light'
  }
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme
  try {
    localStorage.setItem(THEME_KEY, theme)
  } catch {
    // Ignore storage failures in private mode.
  }
}

export function toggleTheme(): Theme {
  const next = readTheme() === 'dark' ? 'light' : 'dark'
  applyTheme(next)
  return next
}
