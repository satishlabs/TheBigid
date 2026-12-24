const THEME_KEY = 'bigid.theme'

export const THEMES = [
  { id: 'harbor', label: 'Harbor', hint: 'Navy and coral' },
  { id: 'slate', label: 'Slate', hint: 'Cool enterprise' },
  { id: 'forest', label: 'Forest', hint: 'Deep green' },
  { id: 'midnight', label: 'Midnight', hint: 'Dark professional' },
] as const

export type Theme = (typeof THEMES)[number]['id']

const THEME_COLORS: Record<Theme, string> = {
  harbor: '#0c2236',
  slate: '#1c2430',
  forest: '#163028',
  midnight: '#0b1b2b',
}

function normalizeTheme(value: string | null): Theme {
  if (value === 'dark' || value === 'midnight') return 'midnight'
  if (value === 'slate' || value === 'forest' || value === 'harbor') return value
  return 'harbor'
}

export function isDarkTheme(theme: Theme) {
  return theme === 'midnight'
}

export function readTheme(): Theme {
  try {
    const stored = localStorage.getItem(THEME_KEY)
    if (stored) return normalizeTheme(stored)
  } catch {
    // Fall through to the document theme when storage is unavailable.
  }
  return normalizeTheme(document.documentElement.dataset.theme ?? null)
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme
  document.documentElement.dataset.mode = isDarkTheme(theme) ? 'dark' : 'light'
  const meta = document.querySelector('meta[name="theme-color"]')
  if (meta) meta.setAttribute('content', THEME_COLORS[theme])
  try {
    localStorage.setItem(THEME_KEY, theme)
  } catch {
    // Ignore storage failures in private mode.
  }
}

export function cycleTheme(): Theme {
  const current = readTheme()
  const index = THEMES.findIndex((item) => item.id === current)
  const next = THEMES[(index + 1) % THEMES.length].id
  applyTheme(next)
  return next
}
