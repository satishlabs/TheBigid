import { describe, expect, it } from 'vitest'
import { citiesFor, coordsFor, resolvePlace, sameCity } from '@/lib/places'

describe('places', () => {
  it('lists cities for a selected country', () => {
    expect(citiesFor('India').map((city) => city.name)).toContain('Bengaluru')
    expect(citiesFor('India').map((city) => city.name)).toContain('Durgapur')
    expect(citiesFor('France').map((city) => city.name)).toContain('Paris')
  })

  it('returns coordinates when city and country are selected', () => {
    expect(coordsFor('India', 'Bengaluru')).toEqual({ latitude: '12.9716', longitude: '77.5946' })
    expect(coordsFor('France', 'Paris')).toEqual({ latitude: '48.8566', longitude: '2.3522' })
    expect(coordsFor('India', '')).toBeNull()
  })

  it('treats Bangalore and Bengaluru as the same city', () => {
    expect(sameCity('Bangalore', 'Bengaluru')).toBe(true)
    expect(resolvePlace('Bangalore', 'India')).toEqual({
      location: 'Bengaluru',
      country: 'India',
      latitude: 12.9716,
      longitude: 77.5946,
    })
  })
})
