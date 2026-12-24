import { useEffect, useState } from 'react'
import { api } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { useToast } from '@/context/toast'
import type { CollectionItem, Insights, PlaceDetails, Poll, Post } from '@/types'

type Going = { postId: number; count: number; people: { username: string }[] }

export function PostExtras({ post }: { post: Post }) {
  const { user } = useAuth()
  const toast = useToast()
  const [poll, setPoll] = useState<Poll | null>(null)
  const [going, setGoing] = useState<Going | null>(null)
  const [place, setPlace] = useState<PlaceDetails | null>(null)
  const [insights, setInsights] = useState<Insights | null>(null)
  const [translated, setTranslated] = useState('')
  const [optionA, setOptionA] = useState('Yes')
  const [optionB, setOptionB] = useState('No')
  const [collections, setCollections] = useState<CollectionItem[]>([])

  useEffect(() => {
    void api(`/api/v1/posts/${post.id}/view`, { method: 'POST' }).catch(() => undefined)
    void api<Poll>(`/api/v1/posts/${post.id}/poll`).then(setPoll).catch(() => setPoll(null))
    if (post.type === 'EVENT') {
      void api<Going>(`/api/v1/posts/${post.id}/going`).then(setGoing).catch(() => setGoing(null))
    }
    if (post.location) {
      void api<PlaceDetails>(`/api/v1/places?location=${encodeURIComponent(post.location)}${post.country ? `&country=${encodeURIComponent(post.country)}` : ''}`)
        .then(setPlace)
        .catch(() => setPlace(null))
    }
    if (user && post.username === user.username) {
      void api<Insights>(`/api/v1/posts/${post.id}/insights`).then(setInsights).catch(() => setInsights(null))
    }
    if (user) {
      void api<CollectionItem[]>('/api/v1/collections').then(setCollections).catch(() => setCollections([]))
    }
  }, [post.id, post.type, post.location, post.country, post.username, user])

  return (
    <section className="card post-extras">
      {place && (
        <div>
          <h3>Place and directions</h3>
          <p>{place.summary}</p>
          <div className="actions">
            <a className="btn" href={place.directionsUrl} target="_blank" rel="noreferrer">Directions</a>
            <a className="btn secondary" href={place.mapsUrl} target="_blank" rel="noreferrer">Map</a>
          </div>
        </div>
      )}
      {going && (
        <div>
          <h3>Who’s going</h3>
          <p>{going.count} {going.count === 1 ? 'person is' : 'people are'} going.</p>
          <div className="chips">{going.people.map((person) => <span key={person.username} className="chip">{person.username}</span>)}</div>
        </div>
      )}
      <div>
        <h3>Poll</h3>
        {poll && poll.options.length > 0 ? (
          <div className="stack">
            {poll.options.map((option) => (
              <button
                key={option.id}
                className={`chip ${option.voted ? 'active' : ''}`}
                onClick={() => {
                  if (!user) return
                  void api<Poll>(`/api/v1/posts/${post.id}/poll/vote`, { method: 'POST', body: JSON.stringify({ optionId: option.id }) })
                    .then(setPoll)
                    .catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not vote', 'warn'))
                }}
              >
                {option.label} · {option.votes}
              </button>
            ))}
          </div>
        ) : user && post.username === user.username ? (
          <div className="actions">
            <input value={optionA} onChange={(e) => setOptionA(e.target.value)} />
            <input value={optionB} onChange={(e) => setOptionB(e.target.value)} />
            <button className="btn" onClick={() => void api<Poll>(`/api/v1/posts/${post.id}/poll`, { method: 'POST', body: JSON.stringify({ options: [optionA, optionB] }) }).then(setPoll)}>
              Add poll
            </button>
          </div>
        ) : <p className="muted">No poll on this ID yet.</p>}
      </div>
      {insights && (
        <div>
          <h3>Author insights</h3>
          <p>{insights.views} views · {insights.rsvps} RSVPs · {insights.comments} comments · {insights.votes} votes</p>
        </div>
      )}
      <div>
        <h3>Language help</h3>
        <button className="btn secondary" onClick={() => void api<{ translated: string }>('/api/v1/translate', { method: 'POST', body: JSON.stringify({ text: post.body || post.title || '', target: 'hi' }) }).then((result) => setTranslated(result.translated))}>
          Translate to Hindi
        </button>
        {translated && <p>{translated}</p>}
      </div>
      {user && collections.length > 0 && (
        <div>
          <h3>Save to collection</h3>
          <div className="chips">
            {collections.map((item) => (
              <button key={item.id} className="chip" onClick={() => void api(`/api/v1/collections/${item.id}/posts`, { method: 'POST', body: JSON.stringify({ postId: post.id }) }).then(() => toast(`Saved to ${item.name}`))}>
                {item.name}
              </button>
            ))}
          </div>
        </div>
      )}
    </section>
  )
}
