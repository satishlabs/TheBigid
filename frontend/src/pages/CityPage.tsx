import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { api } from '@/lib/api'
import { PostCard } from '@/components/PostCard'
import type { CityGroup, PlaceDetails } from '@/types'

export function CityPage() {
  const { location = '' } = useParams()
  const [params] = useSearchParams()
  const country = params.get('country') ?? ''
  const [city, setCity] = useState<CityGroup | null>(null)
  const [place, setPlace] = useState<PlaceDetails | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const query = country ? `?country=${encodeURIComponent(country)}` : ''
    void api<CityGroup>(`/api/v1/cities/${encodeURIComponent(location)}${query}`)
      .then(setCity)
      .catch((err: unknown) => setError(err instanceof Error ? err.message : 'Could not load this city'))
    void api<PlaceDetails>(`/api/v1/places?location=${encodeURIComponent(location)}${country ? `&country=${encodeURIComponent(country)}` : ''}`)
      .then(setPlace)
      .catch(() => setPlace(null))
  }, [location, country])

  if (error) return <div className="card empty"><h2>City unavailable</h2><p>{error}</p></div>
  if (!city) return <p className="card loading">Loading city group...</p>
  return (
    <div className="stack">
      <div className="page-header">
        <p className="eyebrow">City group</p>
        <h1>{city.location}{city.country ? `, ${city.country}` : ''}</h1>
        <p>{city.memberCount} members · {city.postCount} IDs</p>
      </div>
      {place && (
        <section className="card">
          <h3>Place details</h3>
          <p>{place.summary}</p>
          <div className="actions">
            <a className="btn" href={place.directionsUrl} target="_blank" rel="noreferrer">Directions</a>
            <a className="btn secondary" href={place.mapsUrl} target="_blank" rel="noreferrer">Open map</a>
          </div>
        </section>
      )}
      <section className="card">
        <h3>Members</h3>
        <div className="chips">
          {city.members.map((member) => (
            <Link key={member.id} className="chip" to={`/users/${member.username}`}>{member.username}</Link>
          ))}
        </div>
      </section>
      {city.posts.map((post) => <PostCard key={post.id} post={post} onChange={() => undefined} />)}
    </div>
  )
}
