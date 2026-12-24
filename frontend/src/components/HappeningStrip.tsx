import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '@/lib/api'
import type { Happening, Post } from '@/types'

export function HappeningStrip({ location, country }: { location?: string; country?: string }) {
  const [data, setData] = useState<Happening>({ today: [], weekend: [] })

  useEffect(() => {
    const params = new URLSearchParams()
    if (location) params.set('location', location)
    if (country) params.set('country', country)
    void api<Happening>(`/api/v1/events/happening?${params}`).then(setData).catch(() => setData({ today: [], weekend: [] }))
  }, [location, country])

  const render = (title: string, posts: Post[]) => (
    <div className="happening-col">
      <h3>{title}</h3>
      {posts.length === 0 && <p className="muted">Nothing scheduled yet.</p>}
      {posts.slice(0, 4).map((post) => (
        <Link key={post.id} className="related-item" to={`/posts/${post.id}`}>
          <strong>{post.title}</strong>
          <span>{[post.location, post.eventDate ? new Date(post.eventDate).toLocaleString() : ''].filter(Boolean).join(' · ')}</span>
        </Link>
      ))}
    </div>
  )

  return (
    <section className="card happening-strip">
      <div className="insight-head">
        <h2>Happening today and this weekend</h2>
        <span className="muted">Events around your places</span>
      </div>
      <div className="happening-grid">
        {render('Today', data.today)}
        {render('This weekend', data.weekend)}
      </div>
    </section>
  )
}
