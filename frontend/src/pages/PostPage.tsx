import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '@/lib/api'
import { PostCard } from '@/components/PostCard'
import { PostExtras } from '@/components/PostExtras'
import { sameCity } from '@/lib/places'
import type { PageResponse, Post } from '@/types'

export function PostPage() {
  const { id = '' } = useParams()
  const [post, setPost] = useState<Post | null>(null)
  const [related, setRelated] = useState<Post[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    setPost(null)
    setRelated([])
    setError('')
    void api<Post>(`/api/v1/posts/${id}`)
      .then(async (loaded) => {
        setPost(loaded)
        document.title = `${loaded.title || 'Conversation'} · BIGID`
        const feed = await api<PageResponse<Post>>('/api/v1/posts?sort=recent&page=0&size=40&includeNsfw=false')
        const next = feed.content
          .filter((item) => item.id !== loaded.id)
          .filter((item) => sameCity(item.location, loaded.location) || item.tags.some((tag) => loaded.tags.includes(tag)))
          .slice(0, 3)
        setRelated(next)
      })
      .catch((err: unknown) => setError(err instanceof Error ? err.message : 'Could not load this post'))
    return () => {
      document.title = 'BIGID'
    }
  }, [id])

  if (error) {
    return (
      <div className="card empty">
        <h2>This ID is not available</h2>
        <p>{error}</p>
        <Link className="btn" to="/">Back to the feed</Link>
      </div>
    )
  }
  if (!post) return <p className="card loading">Loading post...</p>
  return (
    <div className="stack">
      <div className="page-header">
        <p className="eyebrow">Shared ID</p>
        <h1>{post.title || 'Conversation'}</h1>
        <p>Read the post, follow the thread, and share this page with anyone.</p>
      </div>
      <PostCard post={post} startOpen onChange={setPost} />
      <PostExtras post={post} />
      {related.length > 0 && (
        <section className="card related-card">
          <div className="insight-head">
            <h3>Related IDs</h3>
            <span className="muted">Same city or tags</span>
          </div>
          <div className="related-list">
            {related.map((item) => (
              <Link key={item.id} className="related-item" to={`/posts/${item.id}`}>
                <strong>{item.title || 'Conversation'}</strong>
                <span>{[item.location, item.tags.slice(0, 2).map((tag) => `#${tag}`).join(' ')].filter(Boolean).join(' · ')}</span>
              </Link>
            ))}
          </div>
        </section>
      )}
      <Link className="text-link" to="/">Back to the feed</Link>
    </div>
  )
}
