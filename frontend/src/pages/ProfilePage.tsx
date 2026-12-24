import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { Pagination } from '@/components/Pagination'
import { PostCard } from '@/components/PostCard'
import { useCompose } from '@/context/compose'
import { resolvePlace } from '@/lib/places'
import type { CityFollow, CollectionItem, PageResponse, Post, Recap, SavedView } from '@/types'

const PAGE_SIZE = 5

export function ProfilePage() {
  const { user, refresh } = useAuth()
  const { openComposer } = useCompose()
  const [mine, setMine] = useState<Post[]>([])
  const [commented, setCommented] = useState<Post[]>([])
  const [saved, setSaved] = useState<Post[]>([])
  const [views, setViews] = useState<SavedView[]>([])
  const [cities, setCities] = useState<CityFollow[]>([])
  const [draftReady, setDraftReady] = useState(false)
  const [collections, setCollections] = useState<CollectionItem[]>([])
  const [collectionName, setCollectionName] = useState('')
  const [recap, setRecap] = useState<Recap | null>(null)
  const [verifyToken, setVerifyToken] = useState('')
  const [tab, setTab] = useState<'mine' | 'commented' | 'saved' | 'drafts'>('mine')
  const [page, setPage] = useState(0)
  const home = resolvePlace(user?.location, user?.country, user?.latitude, user?.longitude)
  const startComposer = () => {
    openComposer((post) => {
      setMine((current) => [post, ...current])
      setDraftReady(false)
      setTab('mine')
      setPage(0)
    }, home ?? undefined)
  }

  useEffect(() => {
    if (!user) return
    void api<Post[]>(`/api/v1/users/${user.username}/posts`).then(setMine)
    void api<Post[]>('/api/v1/users/me/commented-posts').then(setCommented)
    void api<PageResponse<Post>>('/api/v1/posts?sort=saved&page=0&size=100').then((result) => setSaved(result.content))
    void api<SavedView[]>('/api/v1/users/me/views').then(setViews).catch(() => setViews([]))
    void api<CityFollow[]>('/api/v1/users/me/cities').then(setCities).catch(() => setCities([]))
    void api<{ payload: string }>('/api/v1/users/me/draft').then((draft) => setDraftReady(Boolean(draft.payload && draft.payload !== '{}'))).catch(() => setDraftReady(false))
    void api<CollectionItem[]>('/api/v1/collections').then(setCollections).catch(() => setCollections([]))
    void api<Recap>('/api/v1/users/me/recap').then(setRecap).catch(() => setRecap(null))
    void refresh()
  }, [user?.username])

  const stats = useMemo(() => ({
    posts: mine.length,
    votes: mine.reduce((sum, post) => sum + post.voteCount, 0),
    comments: mine.reduce((sum, post) => sum + post.commentsCount, 0),
    pushes: user?.pushAvailable ?? 0,
  }), [mine, user])

  const posts = tab === 'mine' ? mine : tab === 'saved' ? saved : commented
  const totalPages = Math.max(1, Math.ceil(posts.length / PAGE_SIZE))
  const pagePosts = posts.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE)

  useEffect(() => { if (page > totalPages - 1) setPage(Math.max(0, totalPages - 1)) }, [page, totalPages])

  if (!user) return <p className="card">Please log in.</p>
  return (
    <div className="stack">
      <div className="card profile-hero">
        <img className="avatar lg" src={mediaUrl(user.avatarPath)} alt="" />
        <div>
          <h1>{user.username}</h1>
          <p className="muted">{user.email} · {user.location} · {user.country}{user.createdAt ? ` · Joined ${new Date(user.createdAt).toLocaleDateString()}` : ''}</p>
          <div className="stat-grid">
            <div><strong>{stats.posts}</strong><span>Posts</span></div>
            <Link className="stat-link" to={`/users/${user.username}`}><strong>{user.followerCount ?? 0}</strong><span>Followers</span></Link>
            <Link className="stat-link" to={`/users/${user.username}`}><strong>{user.followingCount ?? 0}</strong><span>Following</span></Link>
            <div><strong>{user.connectionCount ?? 0}</strong><span>Connections</span></div>
            <div><strong>{stats.votes}</strong><span>Votes received</span></div>
            <div><strong>{stats.comments}</strong><span>Comments</span></div>
            <div><strong>{saved.length}</strong><span>Saved</span></div>
            <div><strong>{stats.pushes}</strong><span>Pushes left</span></div>
          </div>
          {(views.length > 0 || cities.length > 0) && (
            <div className="chips">
              {views.map((view) => <Link key={view.id} className="chip quiet" to={`/?${view.queryString}`}>{view.name}</Link>)}
              {cities.map((city) => <Link key={`${city.location}-${city.country}`} className="chip" to={`/cities/${encodeURIComponent(city.location)}?country=${encodeURIComponent(city.country)}`}>{city.location}</Link>)}
            </div>
          )}
          <div className="actions">
            <button className={`btn ${tab === 'mine' ? '' : 'secondary'}`} onClick={() => { setTab('mine'); setPage(0) }}>My posts</button>
            <button className={`btn ${tab === 'commented' ? '' : 'secondary'}`} onClick={() => { setTab('commented'); setPage(0) }}>Commented posts</button>
            <button className={`btn ${tab === 'saved' ? '' : 'secondary'}`} onClick={() => { setTab('saved'); setPage(0) }}>Saved</button>
            <button className={`btn ${tab === 'drafts' ? '' : 'secondary'}`} onClick={() => { setTab('drafts'); startComposer(); setPage(0) }}>Drafts{draftReady ? ' · 1' : ''}</button>
            {(tab === 'mine' || tab === 'drafts') && (
              <button className="btn" onClick={startComposer}>Create post</button>
            )}
            <Link className="btn secondary" to="/change-avatar">Change avatar</Link>
            <Link className="btn secondary" to="/change-password">Change password</Link>
            <button className="btn secondary" onClick={() => void api('/api/v1/users/me/alerts', { method: 'PUT', body: JSON.stringify({ nearbyAlerts: !user.nearbyAlerts, nearbyRadiusKm: user.nearbyRadiusKm ?? 25 }) }).then(() => refresh())}>
              {user.nearbyAlerts === false ? 'Enable nearby alerts' : 'Nearby alerts on'}
            </button>
            {!user.emailVerified && <button className="btn secondary" onClick={() => void api('/api/v1/auth/verify-email/send', { method: 'POST' })}>Send verification</button>}
            {!user.emailVerified && (
              <>
                <input value={verifyToken} onChange={(e) => setVerifyToken(e.target.value)} placeholder="Verification token" />
                <button className="btn secondary" onClick={() => void api('/api/v1/auth/verify-email', { method: 'POST', body: JSON.stringify({ token: verifyToken.trim() }) }).then(() => refresh())}>Verify email</button>
              </>
            )}
          </div>
          {recap && <p className="muted">This week: {recap.posts} posts · {recap.comments} comments · {recap.rsvps} RSVPs · {recap.newFollowers} followers</p>}
          <div className="actions">
            <input value={collectionName} onChange={(e) => setCollectionName(e.target.value)} placeholder="New collection" />
            <button className="btn secondary" onClick={() => {
              if (!collectionName.trim()) return
              void api<CollectionItem>('/api/v1/collections', { method: 'POST', body: JSON.stringify({ name: collectionName.trim() }) }).then((created) => {
                setCollections((current) => [created, ...current])
                setCollectionName('')
              })
            }}>Save collection</button>
            {collections.map((item) => <span key={item.id} className="chip">{item.name} · {item.postCount}</span>)}
          </div>
        </div>
      </div>
      {tab === 'drafts' && <div className="card empty">{draftReady ? 'You have a saved draft. Open the composer to continue.' : 'No draft saved yet.'}</div>}
      {tab !== 'drafts' && posts.length === 0 && <div className="card empty">No posts in this view yet.</div>}
      {tab !== 'drafts' && pagePosts.map((post) => <PostCard key={post.id} post={post} onDeleted={(id) => {
        setMine((current) => current.filter((item) => item.id !== id))
        setCommented((current) => current.filter((item) => item.id !== id))
        setSaved((current) => current.filter((item) => item.id !== id))
      }} onChange={(updated) => {
        setMine((current) => current.map((item) => item.id === updated.id ? updated : item))
        setCommented((current) => current.map((item) => item.id === updated.id ? updated : item))
        setSaved((current) => updated.saved ? current.map((item) => item.id === updated.id ? updated : item) : current.filter((item) => item.id !== updated.id))
      }} />)}
      <Pagination page={page} totalPages={totalPages} totalElements={posts.length} onChange={setPage} />
    </div>
  )
}
