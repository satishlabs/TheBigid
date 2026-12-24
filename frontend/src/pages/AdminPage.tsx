import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { useToast } from '@/context/toast'
import type { ModerationActionItem, ReportItem } from '@/types'

export function AdminPage() {
  const { user } = useAuth()
  const toast = useToast()
  const [reports, setReports] = useState<ReportItem[]>([])
  const [actions, setActions] = useState<ModerationActionItem[]>([])
  const [error, setError] = useState('')

  const load = async () => {
    try {
      setReports(await api<ReportItem[]>('/api/v1/admin/reports'))
      setActions(await api<ModerationActionItem[]>('/api/v1/admin/actions'))
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load reports')
    }
  }

  useEffect(() => { void load() }, [])

  if (user?.userType !== 'ADMIN') {
    return <div className="card empty"><h2>Admin access required</h2><Link className="btn" to="/">Back to the feed</Link></div>
  }

  return (
    <div className="stack">
      <div className="page-header">
        <p className="eyebrow">Moderation</p>
        <h1>Report queue</h1>
        <p>Review reported IDs, hide them from the public feed, restore them, and see the latest moderation actions.</p>
        <p><Link to="/admin/database">Open database tables and rows</Link></p>
      </div>
      {error && <p className="error">{error}</p>}
      {reports.length === 0 && <div className="card empty">No reports waiting.</div>}
      {reports.map((item) => (
        <article className="card report-row" key={`${item.postId}-${item.reportedAt}`}>
          <div>
            <strong>{item.title || `Post ${item.postId}`}</strong>
            <p className="muted">{item.username} · {item.reason || 'No reason given'}</p>
            <p className="muted">{item.hidden ? 'Hidden from the feed' : 'Visible'}{item.nsfw ? ' · NSFW' : ''}</p>
          </div>
          <div className="actions">
            <Link className="btn secondary" to={`/posts/${item.postId}`}>Open</Link>
            {item.hidden ? (
              <button className="btn" onClick={() => void api(`/api/v1/admin/posts/${item.postId}/unhide`, { method: 'POST' }).then(() => { toast('Post restored'); return load() })}>Unhide</button>
            ) : (
              <button className="btn danger" onClick={() => void api(`/api/v1/admin/posts/${item.postId}/hide`, { method: 'POST' }).then(() => { toast('Post hidden'); return load() })}>Hide</button>
            )}
          </div>
        </article>
      ))}
      <div className="page-header">
        <h2>Recent actions</h2>
        <p>Each hide or restore is recorded with the moderator and time.</p>
      </div>
      {actions.length === 0 && <div className="card empty">No moderation actions yet.</div>}
      {actions.map((item) => (
        <article className="card report-row" key={item.id}>
          <div>
            <strong>{item.action} · {item.title || `Post ${item.postId}`}</strong>
            <p className="muted">{item.adminUsername} · {item.reason || 'No reason given'}</p>
            <p className="muted">{new Date(item.createdAt).toLocaleString()}</p>
          </div>
          <Link className="btn secondary" to={`/posts/${item.postId}`}>Open</Link>
        </article>
      ))}
    </div>
  )
}
