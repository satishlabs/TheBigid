import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { useAuthDialog } from '@/context/auth-dialog'
import { Pagination } from '@/components/Pagination'
import { PostCard } from '@/components/PostCard'
import { MessagesPanel } from '@/components/MessagesPanel'
import { Modal } from '@/components/Modal'
import { useToast } from '@/context/toast'
import type { Post, User } from '@/types'

const PAGE_SIZE = 5

export function UserPostsPage() {
  const { username = '' } = useParams()
  const { user: viewer } = useAuth()
  const { openLogin } = useAuthDialog()
  const toast = useToast()
  const [user, setUser] = useState<User | null>(null)
  const [posts, setPosts] = useState<Post[]>([])
  const [page, setPage] = useState(0)
  const [messaging, setMessaging] = useState(false)
  const [list, setList] = useState<'followers' | 'following' | null>(null)
  const [people, setPeople] = useState<User[]>([])

  const load = () => {
    setPage(0)
    void api<User>(`/api/v1/users/${username}`).then(setUser)
    void api<Post[]>(`/api/v1/users/${username}/posts`).then(setPosts)
  }

  useEffect(() => { load() }, [username, viewer?.username])

  const totalPages = Math.max(1, Math.ceil(posts.length / PAGE_SIZE))
  const pagePosts = posts.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE)

  useEffect(() => { if (page > totalPages - 1) setPage(Math.max(0, totalPages - 1)) }, [page, totalPages])

  const act = (path: string, method: string, ok: string) => {
    if (!viewer) {
      toast('Please log in to continue', 'warn')
      return
    }
    void api<User>(path, { method }).then((updated) => {
      setUser(updated)
      toast(ok)
    }).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Action failed', 'warn'))
  }

  const self = viewer?.username === username

  return (
    <div className="stack">
      <div className="card profile-hero">
        <img className="avatar lg" src={mediaUrl(user?.avatarPath)} alt="" />
        <div>
          <h1>{user?.username || username}</h1>
          <p className="muted">
            {[user?.location, user?.country].filter(Boolean).join(' · ') || 'BIGID member'}
            {user?.createdAt ? ` · Joined ${new Date(user.createdAt).toLocaleDateString()}` : ''}
          </p>
          <div className="stat-grid">
            <div><strong>{user?.postCount ?? posts.length}</strong><span>Public IDs</span></div>
            <button type="button" className="stat-link" onClick={() => void api<User[]>(`/api/v1/users/${username}/followers`).then((items) => { setPeople(items); setList('followers') })}>
              <strong>{user?.followerCount ?? 0}</strong><span>Followers</span>
            </button>
            <button type="button" className="stat-link" onClick={() => void api<User[]>(`/api/v1/users/${username}/following`).then((items) => { setPeople(items); setList('following') })}>
              <strong>{user?.followingCount ?? 0}</strong><span>Following</span>
            </button>
            <div><strong>{user?.connectionCount ?? 0}</strong><span>Connections</span></div>
            <div><strong>{posts.reduce((sum, post) => sum + post.voteCount, 0)}</strong><span>Votes</span></div>
          </div>
          {viewer && !self && (
            <div className="actions">
              <button className={`btn ${user?.following ? '' : 'secondary'}`} onClick={() => act(`/api/v1/users/${username}/follow`, user?.following ? 'DELETE' : 'POST', user?.following ? 'Unfollowed' : 'Following')}>
                {user?.following ? 'Following' : 'Follow'}
              </button>
              {user?.connectionStatus === 'NONE' && <button className="btn" onClick={() => act(`/api/v1/users/${username}/connect`, 'POST', 'Connection request sent')}>Connect</button>}
              {user?.connectionStatus === 'PENDING_OUT' && <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect`, 'DELETE', 'Request cancelled')}>Requested</button>}
              {user?.connectionStatus === 'PENDING_IN' && (
                <>
                  <button className="btn" onClick={() => act(`/api/v1/users/${username}/connect/accept`, 'POST', 'You are now connected')}>Accept</button>
                  <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect/decline`, 'POST', 'Request declined')}>Decline</button>
                </>
              )}
              {user?.connectionStatus === 'CONNECTED' && (
                <>
                  <button className="btn" onClick={() => setMessaging(true)}>Message</button>
                  <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/connect`, 'DELETE', 'Connection removed')}>Connected</button>
                </>
              )}
              <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/mute`, 'POST', 'Member muted')}>{user?.muted ? 'Muted' : 'Mute'}</button>
              <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/block`, 'POST', 'Member blocked')}>{user?.blocked ? 'Blocked' : 'Block'}</button>
              {(user?.muted || user?.blocked) && (
                <button className="btn secondary" onClick={() => act(`/api/v1/users/${username}/relation`, 'DELETE', 'Mute or block cleared')}>Clear mute/block</button>
              )}
            </div>
          )}
          {!viewer && !self && (
            <div className="actions">
              <button className="btn" onClick={openLogin}>Log in to connect</button>
            </div>
          )}
        </div>
      </div>
      {user?.blocked && <div className="card empty">You blocked this member. Their posts stay out of your feed.</div>}
      {posts.length === 0 && <div className="card empty">This member has not published any posts yet.</div>}
      {pagePosts.map((post) => <PostCard key={post.id} post={post} onDeleted={(id) => setPosts((current) => current.filter((item) => item.id !== id))} onChange={(updated) => setPosts((current) => current.map((item) => item.id === updated.id ? updated : item))} />)}
      <Pagination page={page} totalPages={totalPages} totalElements={posts.length} onChange={setPage} />
      {messaging && <MessagesPanel startWith={username} onClose={() => setMessaging(false)} />}
      {list && (
        <Modal title={list === 'followers' ? 'Followers' : 'Following'} onClose={() => setList(null)}>
          {people.length === 0 && <p className="muted">No members in this list yet.</p>}
          <div className="people-list-modal">
            {people.map((person) => (
              <Link key={person.id} className="conversation-row" to={`/users/${person.username}`} onClick={() => setList(null)}>
                <img className="avatar" src={mediaUrl(person.avatarPath)} alt="" />
                <span>
                  <strong>{person.username}</strong>
                  <em>{[person.location, person.country].filter(Boolean).join(', ') || 'BIGID member'}</em>
                </span>
              </Link>
            ))}
          </div>
        </Modal>
      )}
    </div>
  )
}
