import { citiesFor, coordsFor, COUNTRIES, formatCoord } from '@/lib/places'

export interface PlaceValue {
  country: string
  location: string
  latitude: string
  longitude: string
}

export function PlaceFields({
  idPrefix,
  value,
  errors,
  locating,
  onChange,
  onLocate,
}: {
  idPrefix: string
  value: PlaceValue
  errors?: Partial<Record<'country' | 'location' | 'latitude' | 'longitude', string>>
  locating?: boolean
  onChange: (next: PlaceValue) => void
  onLocate?: () => void
}) {
  const cities = citiesFor(value.country)
  const cityNames = cities.map((city) => city.name)
  const cityOptions = value.location && !cityNames.includes(value.location) ? [value.location, ...cityNames] : cityNames
  const catalogCountry = value.country !== 'Other'
  const latitudeOptions = uniqueCoords([
    value.latitude,
    coordsFor(value.country, value.location)?.latitude,
  ])
  const longitudeOptions = uniqueCoords([
    value.longitude,
    coordsFor(value.country, value.location)?.longitude,
  ])

  const setCountry = (country: string) => {
    onChange({ country, location: '', latitude: '', longitude: '' })
  }

  const setCity = (location: string) => {
    const coords = coordsFor(value.country, location)
    onChange({
      ...value,
      location,
      latitude: coords?.latitude ?? value.latitude,
      longitude: coords?.longitude ?? value.longitude,
    })
  }

  return (
    <div className="place-fields">
      <div className="field">
        <label htmlFor={`${idPrefix}-country`}>Country *</label>
        <select id={`${idPrefix}-country`} required value={value.country} onChange={(e) => setCountry(e.target.value)}>
          <option value="">Select a country</option>
          {COUNTRIES.map((country) => <option key={country} value={country}>{country}</option>)}
        </select>
        {errors?.country && <small className="error">{errors.country}</small>}
      </div>
      <div className="field">
        <label htmlFor={`${idPrefix}-city`}>City *</label>
        {catalogCountry ? (
          <select
            id={`${idPrefix}-city`}
            required
            disabled={!value.country}
            value={value.location}
            onChange={(e) => setCity(e.target.value)}
          >
            <option value="">Select a city</option>
            {cityOptions.map((city) => <option key={city} value={city}>{city}</option>)}
          </select>
        ) : (
          <input
            id={`${idPrefix}-city`}
            required
            disabled={!value.country}
            placeholder={value.country ? 'Enter a city' : 'Select a country first'}
            value={value.location}
            onChange={(e) => onChange({ ...value, location: e.target.value })}
          />
        )}
        {errors?.location && <small className="error">{errors.location}</small>}
      </div>
      <div className="coord-row">
        <div className="field">
          <label htmlFor={`${idPrefix}-lat`}>Latitude *</label>
          {value.country === 'Other' ? (
            <input
              id={`${idPrefix}-lat`}
              required
              value={value.latitude}
              onChange={(e) => onChange({ ...value, latitude: e.target.value })}
            />
          ) : (
            <select
              id={`${idPrefix}-lat`}
              required
              disabled={!value.latitude}
              value={value.latitude}
              onChange={(e) => onChange({ ...value, latitude: e.target.value })}
            >
              {!value.latitude && <option value="">{value.location ? 'Waiting for city coordinates' : 'Select a city first'}</option>}
              {latitudeOptions.map((item) => <option key={item} value={item}>{item}</option>)}
            </select>
          )}
          {errors?.latitude && <small className="error">{errors.latitude}</small>}
        </div>
        <div className="field">
          <label htmlFor={`${idPrefix}-lng`}>Longitude *</label>
          {value.country === 'Other' ? (
            <input
              id={`${idPrefix}-lng`}
              required
              value={value.longitude}
              onChange={(e) => onChange({ ...value, longitude: e.target.value })}
            />
          ) : (
            <select
              id={`${idPrefix}-lng`}
              required
              disabled={!value.longitude}
              value={value.longitude}
              onChange={(e) => onChange({ ...value, longitude: e.target.value })}
            >
              {!value.longitude && <option value="">{value.location ? 'Waiting for city coordinates' : 'Select a city first'}</option>}
              {longitudeOptions.map((item) => <option key={item} value={item}>{item}</option>)}
            </select>
          )}
          {errors?.longitude && <small className="error">{errors.longitude}</small>}
        </div>
      </div>
      {value.latitude && value.longitude && (
        <p className="muted coord-readout">Pinned at {value.latitude}, {value.longitude}</p>
      )}
      {onLocate && (
        <button type="button" className="btn secondary" onClick={onLocate}>
          {locating ? 'Finding you...' : 'Use my location'}
        </button>
      )}
    </div>
  )
}

function uniqueCoords(values: Array<string | undefined>) {
  return [...new Set(values.filter((value): value is string => Boolean(value)).map((value) => {
    const numeric = Number(value)
    return Number.isNaN(numeric) ? value : formatCoord(numeric)
  }))]
}
