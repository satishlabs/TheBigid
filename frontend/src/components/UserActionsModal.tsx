import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { useAuthDialog } from '@/context/auth-dialog'
import { useToast } from '@/context/toast'
import type { User } from '@/types'
import { MessagesPanel } from './MessagesPanel'
import { Modal } from './Modal'

export function UserActionsModal({ username, onClose }: { username: string; onClose: () => void }) {
  const { user: viewer } = useAuth()
  const { openLogin } = useAuthDialog()
  const toast = useToast()
  const [person, setPerson] = useState<User | null>(null)
  const [messaging, setMessaging] = useState(false)

  const load = () => {
    void api<User>(`/api/v1/users/${username}`).then(setPerson).catch((err: unknown) => {
      toast(err instanceof Error ? err.message : 'Could not load member', 'warn')
    })
  }

  useEffect(() => { load() }, [username])

  const act = (path: string, method: string, ok: string) => {
    if (!viewer) {
      toast('Please log in to continue', 'warn')
      return
    }
    void api<User>(path, { method }).then((updated) => {
      setPerson(updated)
      toast(ok)
    }).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Action failed', 'warn'))
  }

  const self = viewer?.username === username
  const status = person?.connectionStatus ?? 'NONE'

  if (messaging) {
    return <MessagesPanel startWith={username} onClose={onClose} />
  }

  return (
    <Modal title={person?.username || username} onClose={onClose}>
      <div className="person-card">
        <img className="avatar lg" src={mediaUrl(person?.avatarPath)} alt="" />
        <div>
          <p className="muted">{[person?.location, person?.country].filter(Boolean).join(' · ') || 'BIGID member'}</p>
          <div className="stat-grid compact">
            <div><strong>{person?.followerCount ?? 0}</strong><span>Followers</span></div>
            <div><strong>{person?.connectionCount ?? 0}</strong><span>Connections</span></div>
            <div><strong>{person?.postCount ?? 0}</strong><span>Posts</span></div>
          </div>
        </div>
      </div>
      <div className="actions person-actions">
        <Link className="btn secondary" to={`/users/${username}`} onClick={onClose}>View profile</Link>
        {!self && viewer && (
          <>
            <button className={`btn ${person?.following ? '' : 'secondary'}`} onClick={() => act(`/api/v1/users/${username}/follow`, person?.following ? 'DELETE' : 'POST', person?.following ? 'Unfollowed' : 'Following')}>
              {person?.following ? 'Following' : 'Follow'}
            </button>
            {status === 'NONE' && (
              <button className="btn" onClick={() => act(`/api/v1/users/${username}/connect`, 'POST', 'Connection request sent')}>Connect</button>
            )}
            {status === 'PENDING_OUT' && (
              <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect`, 'DELETE', 'Request cancelled')}>Requested</button>
            )}
            {status === 'PENDING_IN' && (
              <>
                <button className="btn" onClick={() => act(`/api/v1/users/${username}/connect/accept`, 'POST', 'You are now connected')}>Accept</button>
                <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect/decline`, 'POST', 'Request declined')}>Decline</button>
              </>
            )}
            {status === 'CONNECTED' && (
              <>
                <button className="btn" onClick={() => setMessaging(true)}>Message</button>
                <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect`, 'DELETE', 'Connection removed')}>Connected</button>
              </>
            )}
          </>
        )}
        {!viewer && <button className="btn" onClick={() => { onClose(); openLogin() }}>Log in to connect</button>}
      </div>
      <p className="muted">Follow to see their posts in Following. Connect to send a private message.</p>
    </Modal>
  )
}
