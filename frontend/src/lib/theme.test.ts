import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { applyTheme, cycleTheme, readTheme } from '@/lib/theme'

const store = new Map<string, string>()

beforeEach(() => {
  store.clear()
  Object.defineProperty(window, 'localStorage', {
    configurable: true,
    value: {
      getItem: (key: string) => store.get(key) ?? null,
      setItem: (key: string, value: string) => { store.set(key, value) },
      removeItem: (key: string) => { store.delete(key) },
      clear: () => { store.clear() },
    },
  })
})

afterEach(() => {
  store.clear()
  document.documentElement.removeAttribute('data-theme')
  document.documentElement.removeAttribute('data-mode')
})

describe('theme', () => {
  it('maps the old dark preference to midnight', () => {
    localStorage.setItem('bigid.theme', 'dark')
    expect(readTheme()).toBe('midnight')
  })

  it('applies a named professional theme', () => {
    applyTheme('forest')
    expect(document.documentElement.dataset.theme).toBe('forest')
    expect(document.documentElement.dataset.mode).toBe('light')
    expect(localStorage.getItem('bigid.theme')).toBe('forest')
  })

  it('cycles through the available themes', () => {
    applyTheme('harbor')
    expect(cycleTheme()).toBe('slate')
    expect(cycleTheme()).toBe('forest')
    expect(cycleTheme()).toBe('midnight')
    expect(document.documentElement.dataset.mode).toBe('dark')
    expect(cycleTheme()).toBe('harbor')
  })
})
