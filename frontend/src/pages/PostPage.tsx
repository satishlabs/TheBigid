import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '@/lib/api'
import { PostCard } from '@/components/PostCard'
import { PostExtras } from '@/components/PostExtras'
import { sameCity } from '@/lib/places'
import type { PageResponse, Post } from '@/types'

export function PostPage() {
  const { id = '' } = useParams()
  const navigate = useNavigate()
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
          .filter((item) => sameCity(item.location, loaded.location) || item.type === loaded.type)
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
        <p>{post.privatePost ? 'This private ID is visible only to you. You can still vote, comment, save, share, edit, and delete it here.' : 'Read the post, follow the thread, and use the same actions as the feed.'}</p>
      </div>
      <PostCard post={post} startOpen onChange={setPost} onDeleted={() => navigate('/')} />
      <PostExtras post={post} />
      {related.length > 0 && (
        <section className="card related-card">
          <div className="insight-head">
            <h3>Related IDs</h3>
            <span className="muted">Same city or type</span>
          </div>
          <div className="related-list">
            {related.map((item) => (
              <Link key={item.id} className="related-item" to={`/posts/${item.id}`}>
                <strong>{item.title || 'Conversation'}</strong>
                <span>{[item.location, item.type].filter(Boolean).join(' · ')}</span>
              </Link>
            ))}
          </div>
        </section>
      )}
      <Link className="text-link" to="/">Back to the feed</Link>
    </div>
  )
}
