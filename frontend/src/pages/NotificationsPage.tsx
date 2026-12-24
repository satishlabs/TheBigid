import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '@/lib/api'
import { Pagination } from '@/components/Pagination'
import { timeAgo } from '@/lib/time'
import { useToast } from '@/context/toast'
import type { NotificationItem } from '@/types'

const LABELS: Record<string, string> = {
  COMMENT: 'Comment',
  NEWCOMMENT: 'Comment',
  REPLY: 'Reply',
  NEWREPLY: 'Reply',
  FOLLOW: 'Follow',
  PUSH: 'Push',
  VOTE: 'Vote',
  LIKE: 'Like',
  DISLIKE: 'Dislike',
  SAVE: 'Save',
  FOLLOWING: 'Follow',
  NSFW: 'Report',
  CONNECT: 'Connect',
  CONNECTED: 'Connected',
  MESSAGE: 'Message',
}

const PAGE_SIZE = 6

export function NotificationsPage() {
  const toast = useToast()
  const [items, setItems] = useState<NotificationItem[]>([])
  const [filter, setFilter] = useState<'all' | 'unread'>('all')
  const [page, setPage] = useState(0)

  const load = async () => setItems(await api<NotificationItem[]>('/api/v1/notifications'))
  useEffect(() => { void load() }, [])

  const visible = useMemo(
    () => filter === 'unread' ? items.filter((item) => item.status !== 'READ') : items,
    [filter, items],
  )
  const totalPages = Math.max(1, Math.ceil(visible.length / PAGE_SIZE))
  const pageItems = visible.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE)
  const unread = items.filter((item) => item.status !== 'READ').length

  useEffect(() => { setPage(0) }, [filter])
  useEffect(() => { if (page > totalPages - 1) setPage(Math.max(0, totalPages - 1)) }, [page, totalPages])

  const markRead = async (id: number) => {
    await api(`/api/v1/notifications/${id}/read`, { method: 'PUT' })
    await load()
  }

  return (
    <div className="stack">
      <section className="notes-hero">
        <div>
          <p className="eyebrow light">Inbox</p>
          <h1>Notifications</h1>
          <p>Comments, replies, follows, and activity on posts you care about.</p>
        </div>
        <div className="notes-hero-stats">
          <div><strong>{items.length}</strong><span>Total</span></div>
          <div><strong>{unread}</strong><span>Unread</span></div>
        </div>
      </section>
      <div className="card notes-panel">
        <div className="toolbar">
          <div className="chips">
            <button className={`chip ${filter === 'all' ? 'active' : ''}`} onClick={() => setFilter('all')}>All {items.length}</button>
            <button className={`chip ${filter === 'unread' ? 'active' : ''}`} onClick={() => setFilter('unread')}>Unread {unread}</button>
          </div>
          <button className="btn secondary" onClick={() => void api('/api/v1/notifications/read-all', { method: 'PUT' }).then(() => { toast('All notifications marked read'); return load() })}>Mark all read</button>
        </div>
        {visible.length === 0 && (
          <div className="empty notes-empty">
            <h2>You are all caught up</h2>
            <p>New comments, replies, and follows will land here.</p>
          </div>
        )}
        <div className="notes-list">
          {pageItems.map((item) => (
            <article key={item.id} className={`notice notice-${item.type.toLowerCase()} ${item.status !== 'READ' ? 'unread' : ''}`}>
              <div className="notice-mark" aria-hidden="true">{(LABELS[item.type] || item.type).slice(0, 1)}</div>
              <div className="notice-body">
                <div className="notice-meta">
                  <span className="chip quiet">{LABELS[item.type] || item.type}</span>
                  {item.status !== 'READ' && <span className="unread-dot">Unread</span>}
                  <small className="muted">{timeAgo(item.createdAt)}</small>
                </div>
                <p>{item.message}</p>
                <small className="muted">{item.actorUsername ? `From ${item.actorUsername}` : 'BIGID'} · {new Date(item.createdAt).toLocaleString()}</small>
              </div>
              <div className="actions">
                {item.postId && <Link className="btn secondary" to={`/notifications/${item.postId}`} onClick={() => { if (item.status !== 'READ') void markRead(item.id) }}>Open</Link>}
                {!item.postId && (item.type === 'MESSAGE' || item.type === 'CONNECT' || item.type === 'CONNECTED') && (
                  <Link className="btn secondary" to="/messages" onClick={() => { if (item.status !== 'READ') void markRead(item.id) }}>Open</Link>
                )}
                {!item.postId && item.actorUsername && item.type !== 'MESSAGE' && item.type !== 'CONNECT' && item.type !== 'CONNECTED' && (
                  <Link className="btn secondary" to={`/users/${item.actorUsername}`} onClick={() => { if (item.status !== 'READ') void markRead(item.id) }}>Open</Link>
                )}
                {item.status !== 'READ' && <button className="btn" onClick={() => void markRead(item.id).then(() => toast('Marked read'))}>Mark read</button>}
              </div>
            </article>
          ))}
        </div>
        <Pagination page={page} totalPages={totalPages} totalElements={visible.length} onChange={setPage} />
      </div>
    </div>
  )
}
