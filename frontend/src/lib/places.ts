export interface CityPlace {
  name: string
  latitude: number
  longitude: number
}

export interface CountryPlace {
  name: string
  latitude: number
  longitude: number
  cities: CityPlace[]
}

export const PLACE_CATALOG: CountryPlace[] = [
  {
    name: 'India',
    latitude: 20.5937,
    longitude: 78.9629,
    cities: [
      { name: 'Bengaluru', latitude: 12.9716, longitude: 77.5946 },
      { name: 'Mumbai', latitude: 19.076, longitude: 72.8777 },
      { name: 'Delhi', latitude: 28.6139, longitude: 77.209 },
      { name: 'Hyderabad', latitude: 17.385, longitude: 78.4867 },
      { name: 'Chennai', latitude: 13.0827, longitude: 80.2707 },
      { name: 'Kolkata', latitude: 22.5726, longitude: 88.3639 },
      { name: 'Pune', latitude: 18.5204, longitude: 73.8567 },
      { name: 'Ahmedabad', latitude: 23.0225, longitude: 72.5714 },
      { name: 'Jaipur', latitude: 26.9124, longitude: 75.7873 },
      { name: 'Kochi', latitude: 9.9312, longitude: 76.2673 },
      { name: 'Durgapur', latitude: 23.5204, longitude: 87.3119 },
    ],
  },
  {
    name: 'United States',
    latitude: 37.0902,
    longitude: -95.7129,
    cities: [
      { name: 'New York', latitude: 40.7128, longitude: -74.006 },
      { name: 'San Francisco', latitude: 37.7749, longitude: -122.4194 },
      { name: 'Los Angeles', latitude: 34.0522, longitude: -118.2437 },
      { name: 'Chicago', latitude: 41.8781, longitude: -87.6298 },
      { name: 'Seattle', latitude: 47.6062, longitude: -122.3321 },
      { name: 'Austin', latitude: 30.2672, longitude: -97.7431 },
      { name: 'Boston', latitude: 42.3601, longitude: -71.0589 },
      { name: 'Miami', latitude: 25.7617, longitude: -80.1918 },
    ],
  },
  {
    name: 'United Kingdom',
    latitude: 55.3781,
    longitude: -3.436,
    cities: [
      { name: 'London', latitude: 51.5074, longitude: -0.1278 },
      { name: 'Manchester', latitude: 53.4808, longitude: -2.2426 },
      { name: 'Edinburgh', latitude: 55.9533, longitude: -3.1883 },
      { name: 'Birmingham', latitude: 52.4862, longitude: -1.8904 },
      { name: 'Bristol', latitude: 51.4545, longitude: -2.5879 },
    ],
  },
  {
    name: 'Canada',
    latitude: 56.1304,
    longitude: -106.3468,
    cities: [
      { name: 'Toronto', latitude: 43.6532, longitude: -79.3832 },
      { name: 'Vancouver', latitude: 49.2827, longitude: -123.1207 },
      { name: 'Montreal', latitude: 45.5017, longitude: -73.5673 },
      { name: 'Calgary', latitude: 51.0447, longitude: -114.0719 },
      { name: 'Ottawa', latitude: 45.4215, longitude: -75.6972 },
    ],
  },
  {
    name: 'Australia',
    latitude: -25.2744,
    longitude: 133.7751,
    cities: [
      { name: 'Sydney', latitude: -33.8688, longitude: 151.2093 },
      { name: 'Melbourne', latitude: -37.8136, longitude: 144.9631 },
      { name: 'Brisbane', latitude: -27.4698, longitude: 153.0251 },
      { name: 'Perth', latitude: -31.9523, longitude: 115.8613 },
      { name: 'Adelaide', latitude: -34.9285, longitude: 138.6007 },
    ],
  },
  {
    name: 'Germany',
    latitude: 51.1657,
    longitude: 10.4515,
    cities: [
      { name: 'Berlin', latitude: 52.52, longitude: 13.405 },
      { name: 'Munich', latitude: 48.1351, longitude: 11.582 },
      { name: 'Hamburg', latitude: 53.5511, longitude: 9.9937 },
      { name: 'Frankfurt', latitude: 50.1109, longitude: 8.6821 },
      { name: 'Cologne', latitude: 50.9375, longitude: 6.9603 },
    ],
  },
  {
    name: 'France',
    latitude: 46.2276,
    longitude: 2.2137,
    cities: [
      { name: 'Paris', latitude: 48.8566, longitude: 2.3522 },
      { name: 'Lyon', latitude: 45.764, longitude: 4.8357 },
      { name: 'Marseille', latitude: 43.2965, longitude: 5.3698 },
      { name: 'Toulouse', latitude: 43.6047, longitude: 1.4442 },
      { name: 'Nice', latitude: 43.7102, longitude: 7.262 },
    ],
  },
  {
    name: 'Singapore',
    latitude: 1.3521,
    longitude: 103.8198,
    cities: [
      { name: 'Singapore', latitude: 1.3521, longitude: 103.8198 },
    ],
  },
  {
    name: 'United Arab Emirates',
    latitude: 23.4241,
    longitude: 53.8478,
    cities: [
      { name: 'Dubai', latitude: 25.2048, longitude: 55.2708 },
      { name: 'Abu Dhabi', latitude: 24.4539, longitude: 54.3773 },
      { name: 'Sharjah', latitude: 25.3463, longitude: 55.4209 },
    ],
  },
  {
    name: 'Japan',
    latitude: 36.2048,
    longitude: 138.2529,
    cities: [
      { name: 'Tokyo', latitude: 35.6762, longitude: 139.6503 },
      { name: 'Osaka', latitude: 34.6937, longitude: 135.5023 },
      { name: 'Kyoto', latitude: 35.0116, longitude: 135.7681 },
      { name: 'Yokohama', latitude: 35.4437, longitude: 139.638 },
      { name: 'Sapporo', latitude: 43.0618, longitude: 141.3545 },
    ],
  },
  {
    name: 'Brazil',
    latitude: -14.235,
    longitude: -51.9253,
    cities: [
      { name: 'Sao Paulo', latitude: -23.5558, longitude: -46.6396 },
      { name: 'Rio de Janeiro', latitude: -22.9068, longitude: -43.1729 },
      { name: 'Brasilia', latitude: -15.7975, longitude: -47.8919 },
      { name: 'Salvador', latitude: -12.9777, longitude: -38.5016 },
    ],
  },
  {
    name: 'South Africa',
    latitude: -30.5595,
    longitude: 22.9375,
    cities: [
      { name: 'Cape Town', latitude: -33.9249, longitude: 18.4241 },
      { name: 'Johannesburg', latitude: -26.2041, longitude: 28.0473 },
      { name: 'Durban', latitude: -29.8587, longitude: 31.0218 },
      { name: 'Pretoria', latitude: -25.7479, longitude: 28.2293 },
    ],
  },
  {
    name: 'Other',
    latitude: 0,
    longitude: 0,
    cities: [],
  },
]

export const COUNTRIES = PLACE_CATALOG.map((country) => country.name)

export function countryPlace(country: string) {
  return PLACE_CATALOG.find((item) => item.name === country)
}

export function citiesFor(country: string) {
  return countryPlace(country)?.cities ?? []
}

export function cityPlace(country: string, city: string) {
  return citiesFor(country).find((item) => item.name === city)
}

export function formatCoord(value: number) {
  return value.toFixed(4)
}

export function coordsFor(country: string, city: string) {
  const match = cityPlace(country, city)
  if (!match) return null
  return {
    latitude: formatCoord(match.latitude),
    longitude: formatCoord(match.longitude),
  }
}

export function canonicalCity(location?: string) {
  const city = location?.trim().toLowerCase() ?? ''
  return city === 'bangalore' ? 'bengaluru' : city
}

export function sameCity(left?: string, right?: string) {
  return Boolean(left && right && canonicalCity(left) === canonicalCity(right))
}

export function resolvePlace(location?: string, country?: string, latitude?: number, longitude?: number) {
  if (latitude != null && longitude != null) {
    return { location: location || 'Current location', country: country || '', latitude, longitude }
  }
  if (location && country) {
    const city = cityPlace(country, location) || (location.toLowerCase() === 'bangalore' ? cityPlace('India', 'Bengaluru') : undefined)
    if (city) return { location: city.name, country, latitude: city.latitude, longitude: city.longitude }
  }
  return null
}

export function nearestPlace(latitude: number, longitude: number) {
  let best: { country: string; city: string; latitude: number; longitude: number; distance: number } | null = null
  for (const country of PLACE_CATALOG) {
    for (const city of country.cities) {
      const distance = (city.latitude - latitude) ** 2 + (city.longitude - longitude) ** 2
      if (!best || distance < best.distance) {
        best = { country: country.name, city: city.name, latitude: city.latitude, longitude: city.longitude, distance }
      }
    }
  }
  return best
}
