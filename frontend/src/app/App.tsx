import { useEffect, useRef, useState } from 'react'
import { Link, Route, Routes, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { MessagesPanel, Modal } from '@/components'
import {
  AdminPage,
  ChangeAvatarPage,
  ChangePasswordPage,
  CityPage,
  DatabasePage,
  FeedPage,
  LoginPage,
  MessagesPage,
  NotificationDetailPage,
  NotificationsPage,
  PostPage,
  ProfilePage,
  RegisterPage,
  UserPostsPage,
} from '@/pages'
import { useCompose } from '@/context/compose'
import { useAuthDialog } from '@/context/auth-dialog'
import { applyTheme, cycleTheme, isDarkTheme, readTheme, THEMES, type Theme } from '@/lib/theme'
import { timeAgo } from '@/lib/time'
import type { NotificationItem, SearchResult } from '@/types'

function RequireAuth({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth()
  const { openLogin } = useAuthDialog()
  if (loading) return <p className="card loading">Loading your session...</p>
  if (!user) {
    return (
      <div className="card empty">
        <h2>Sign in to continue</h2>
        <p>Log in or create an account to open this page.</p>
        <button className="btn" onClick={openLogin}>Log in</button>
      </div>
    )
  }
  return children
}

export default function App() {
  const { user, logout, refresh } = useAuth()
  const { openComposer } = useCompose()
  const { openLogin, openRegister } = useAuthDialog()
  const navigate = useNavigate()
  const location = useLocation()
  const [params, setParams] = useSearchParams()
  const urlQuery = params.get('q') ?? ''
  const query = urlQuery.trim()
  const [search, setSearch] = useState(query)
  const [openNotes, setOpenNotes] = useState(false)
  const [openMenu, setOpenMenu] = useState(false)
  const [notes, setNotes] = useState<NotificationItem[]>([])
  const notesRef = useRef<HTMLDivElement>(null)
  const menuRef = useRef<HTMLDivElement>(null)
  const searchRef = useRef<HTMLInputElement>(null)
  const seenNotes = useRef<Set<number>>(new Set())
  const [theme, setTheme] = useState<Theme>(readTheme())
  const [themeOpen, setThemeOpen] = useState(false)
  const themeRef = useRef<HTMLDivElement>(null)
  const [helpOpen, setHelpOpen] = useState(false)
  const [messagesOpen, setMessagesOpen] = useState(false)
  const [unreadMessages, setUnreadMessages] = useState(0)
  const [remindersOn, setRemindersOn] = useState(() => typeof Notification !== 'undefined' && Notification.permission === 'granted')
  const [liveNote, setLiveNote] = useState('')
  const [searchOpen, setSearchOpen] = useState(false)
  const [searchHits, setSearchHits] = useState<SearchResult | null>(null)
  const searchBoxRef = useRef<HTMLFormElement>(null)
  const [onboardingDismissed, setOnboardingDismissed] = useState(false)

  const finishOnboarding = async () => {
    setOnboardingDismissed(true)
    try {
      await api('/api/v1/users/me/onboarding', {
        method: 'PUT',
        body: JSON.stringify({ complete: true, nearbyAlerts: true }),
      })
      await refresh()
    } catch {
      // Keep the popup closed even if the save request fails.
    }
  }

  useEffect(() => {
    applyTheme(theme)
  }, [theme])

  useEffect(() => {
    setOnboardingDismissed(false)
  }, [user?.id])

  useEffect(() => {
    if (!user) return
    const loadNotes = () => {
      void api<NotificationItem[]>('/api/v1/notifications').then((items) => {
        setNotes(items)
        if (remindersOn && typeof Notification !== 'undefined' && Notification.permission === 'granted') {
          items.filter((item) => item.status !== 'READ' && !seenNotes.current.has(item.id)).forEach((item) => {
            seenNotes.current.add(item.id)
            new Notification('BIGID', { body: item.message || item.type, icon: '/images/logo.png' })
          })
        } else {
          items.forEach((item) => seenNotes.current.add(item.id))
        }
      }).catch(() => setNotes([]))
    }
    const loadMessages = () => {
      void api<{ unreadCount: number }>('/api/v1/conversations/unread-count').then((result) => setUnreadMessages(result.unreadCount)).catch(() => setUnreadMessages(0))
    }
    loadNotes()
    loadMessages()
    const timer = window.setInterval(() => {
      loadNotes()
      loadMessages()
    }, 30000)
    return () => window.clearInterval(timer)
  }, [user, remindersOn])

  useEffect(() => {
    if (!user) return
    const token = localStorage.getItem('bigid.token')
    if (!token) return
    const controller = new AbortController()
    void fetch('/api/v1/live', { headers: { Authorization: `Bearer ${token}` }, signal: controller.signal })
      .then(async (response) => {
        if (!response.body) return
        const reader = response.body.getReader()
        const decoder = new TextDecoder()
        let buffer = ''
        while (true) {
          const { done, value } = await reader.read()
          if (done) break
          buffer += decoder.decode(value, { stream: true })
          const parts = buffer.split('\n\n')
          buffer = parts.pop() ?? ''
          for (const part of parts) {
            const dataLine = part.split('\n').find((line) => line.startsWith('data:'))
            if (!dataLine) continue
            try {
              const payload = JSON.parse(dataLine.slice(5).trim()) as { message?: string }
              if (payload.message) setLiveNote(payload.message)
            } catch {
              // Ignore keep-alive chunks that are not JSON events.
            }
          }
        }
      })
      .catch(() => undefined)
    return () => controller.abort()
  }, [user])

  useEffect(() => {
    setSearch(urlQuery)
  }, [urlQuery])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = search.trim()
      if (next === query) return
      const nextParams = new URLSearchParams(params)
      if (next) nextParams.set('q', next)
      else nextParams.delete('q')
      setParams(nextParams, { replace: true })
    }, 280)
    return () => window.clearTimeout(timer)
  }, [search, query, params, setParams])

  useEffect(() => {
    const next = search.trim()
    if (next.length < 2) {
      setSearchHits(null)
      setSearchOpen(false)
      return
    }
    const timer = window.setTimeout(() => {
      void api<SearchResult>(`/api/v1/search?q=${encodeURIComponent(next)}`)
        .then((result) => {
          setSearchHits(result)
          setSearchOpen(true)
        })
        .catch(() => setSearchHits(null))
    }, 180)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    const onPointer = (event: MouseEvent) => {
      if (!searchBoxRef.current?.contains(event.target as Node)) setSearchOpen(false)
    }
    document.addEventListener('mousedown', onPointer)
    return () => document.removeEventListener('mousedown', onPointer)
  }, [])

  useEffect(() => {
    if (location.pathname.startsWith('/posts/')) return
    const titles: Record<string, string> = {
      '/': 'BIGID',
      '/login': 'Log in · BIGID',
      '/register': 'Create account · BIGID',
      '/profile': 'Profile · BIGID',
      '/notifications': 'Notifications · BIGID',
      '/messages': 'Messages · BIGID',
      '/change-password': 'Change password · BIGID',
      '/change-avatar': 'Change avatar · BIGID',
      '/admin': 'Admin · BIGID',
      '/admin/database': 'Database · BIGID',
    }
    document.title = titles[location.pathname] ?? (location.pathname.startsWith('/users/') ? `${location.pathname.slice(7)} · BIGID` : 'BIGID')
  }, [location.pathname])

  useEffect(() => {
    const onPointer = (event: MouseEvent) => {
      if (!notesRef.current?.contains(event.target as Node)) setOpenNotes(false)
      if (!menuRef.current?.contains(event.target as Node)) setOpenMenu(false)
      if (!themeRef.current?.contains(event.target as Node)) setThemeOpen(false)
    }
    document.addEventListener('mousedown', onPointer)
    return () => document.removeEventListener('mousedown', onPointer)
  }, [])

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null
      const typing = target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'SELECT' || target.isContentEditable)
      if (event.key === '?' && !typing) {
        event.preventDefault()
        setHelpOpen((value) => !value)
        return
      }
      if (typing) return
      if (event.key === '/') {
        event.preventDefault()
        searchRef.current?.focus()
      }
      if (event.key === 'n' && user) {
        event.preventDefault()
        openComposer()
      }
      if (event.key === 'd') {
        event.preventDefault()
        setTheme(cycleTheme())
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [navigate, openComposer, user])

  const unread = notes.filter((item) => item.status !== 'READ').length

  return (
    <div className="app">
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="topbar">
        <div className="topbar-inner">
          <Link className="brand" to="/">
            <img src="/images/logo.png" alt="" />
            <span>BIGID</span>
          </Link>
          <form
            ref={searchBoxRef}
            className="search"
            onSubmit={(event) => {
              event.preventDefault()
              const nextParams = new URLSearchParams(params)
              const next = search.trim()
              if (next) nextParams.set('q', next)
              else nextParams.delete('q')
              setSearchOpen(false)
              navigate({ pathname: '/', search: nextParams.toString() })
            }}
          >
            <input
              ref={searchRef}
              placeholder="Search as you type: posts, people, places"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              onFocus={() => { if (searchHits) setSearchOpen(true) }}
            />
            {searchOpen && searchHits && (
              <div className="search-panel">
                {searchHits.posts.length === 0 && searchHits.people.length === 0 && searchHits.places.length === 0 && (
                  <p className="muted">No matches yet.</p>
                )}
                {searchHits.posts.slice(0, 5).map((post) => (
                  <Link key={`post-${post.id}`} to={`/posts/${post.id}`} onClick={() => setSearchOpen(false)}>
                    <strong>{post.title || 'Untitled ID'}</strong>
                    <span>{post.location || 'Worldwide'} · {post.type}</span>
                  </Link>
                ))}
                {searchHits.people.slice(0, 4).map((person) => (
                  <Link key={`person-${person.id}`} to={`/users/${person.username}`} onClick={() => setSearchOpen(false)}>
                    <strong>{person.username}</strong>
                    <span>{person.location || 'Member'}</span>
                  </Link>
                ))}
                {searchHits.places.slice(0, 4).map((place) => (
                  <Link key={`place-${place.title}`} to={`/cities/${encodeURIComponent(place.location || place.title)}${place.subtitle ? `?country=${encodeURIComponent(place.subtitle)}` : ''}`} onClick={() => setSearchOpen(false)}>
                    <strong>{place.title}</strong>
                    <span>{place.subtitle || 'Place'}</span>
                  </Link>
                ))}
              </div>
            )}
          </form>
          <div className="topbar-actions">
            <div className="theme-picker" ref={themeRef}>
              <button
                className="icon-btn compact"
                onClick={() => { setThemeOpen((value) => !value); setOpenNotes(false); setOpenMenu(false) }}
                aria-label="Choose theme"
                aria-expanded={themeOpen}
              >
                {isDarkTheme(theme) ? (
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                    <path d="M20 14.5A8.5 8.5 0 1 1 9.5 4 7 7 0 0 0 20 14.5z" />
                  </svg>
                ) : (
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                    <circle cx="12" cy="12" r="4" />
                    <path d="M12 3v2M12 19v2M4.2 4.2l1.4 1.4M18.4 18.4l1.4 1.4M3 12h2M19 12h2M4.2 19.8l1.4-1.4M18.4 5.6l1.4-1.4" />
                  </svg>
                )}
              </button>
              {themeOpen && (
                <div className="menu pop theme-menu">
                  {THEMES.map((item) => (
                    <button
                      key={item.id}
                      className={theme === item.id ? 'active' : ''}
                      onClick={() => {
                        setTheme(item.id)
                        setThemeOpen(false)
                      }}
                    >
                      <span className={`theme-swatch theme-swatch-${item.id}`} aria-hidden="true" />
                      <span>
                        <strong>{item.label}</strong>
                        <em>{item.hint}</em>
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
            <button className="icon-btn compact" onClick={() => setHelpOpen(true)} aria-label="Keyboard shortcuts">?</button>
            {!user && <button className="text-link" onClick={openRegister}>Create account</button>}
            {!user && <button className="btn" onClick={openLogin}>Log in</button>}
            {user && <button className="btn" onClick={() => openComposer()}>Create ID</button>}
            {user && (
              <button className="icon-btn notes-trigger" onClick={() => setMessagesOpen(true)}>
                Messages
                {unreadMessages > 0 && <span className="badge">{unreadMessages}</span>}
              </button>
            )}
            {user && (
              <div className="account" ref={notesRef}>
                <button className={`icon-btn notes-trigger ${unread ? 'pulse' : ''}`} onClick={() => { setOpenNotes((value) => !value); setOpenMenu(false) }}>
                  <span className="notes-bell" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.8">
                      <path d="M6 9a6 6 0 1 1 12 0c0 7 3 7 3 9H3c0-2 3-2 3-9" />
                      <path d="M10 20a2 2 0 0 0 4 0" />
                    </svg>
                  </span>
                  Notifications
                  {unread > 0 && <span className="badge">{unread}</span>}
                </button>
                {openNotes && (
                  <div className="dropdown notes-dropdown pop">
                    <div className="notes-dropdown-head">
                      <div>
                        <strong>Notifications</strong>
                        <p>{unread ? `${unread} unread` : 'You are up to date'}</p>
                      </div>
                      {unread > 0 && (
                        <button className="linkish" onClick={() => void api('/api/v1/notifications/read-all', { method: 'PUT' }).then(() => api<NotificationItem[]>('/api/v1/notifications').then(setNotes))}>
                          Mark all read
                        </button>
                      )}
                    </div>
                    {notes.length === 0 && <div className="dropdown-item muted">No notifications yet.</div>}
                    {notes.slice(0, 6).map((item) => (
                      <Link
                        className={`note-row note-${item.type.toLowerCase()} ${item.status !== 'READ' ? 'unread' : ''}`}
                        key={item.id}
                        to={item.postId ? `/posts/${item.postId}` : item.type === 'MESSAGE' || item.type === 'CONNECT' || item.type === 'CONNECTED' ? '/messages' : item.actorUsername ? `/users/${item.actorUsername}` : '/notifications'}
                        onClick={() => {
                          setOpenNotes(false)
                          if (item.status !== 'READ') {
                            void api(`/api/v1/notifications/${item.id}/read`, { method: 'PUT' }).then(() => {
                              setNotes((current) => current.map((note) => note.id === item.id ? { ...note, status: 'READ' } : note))
                            })
                          }
                        }}
                      >
                        <span className="note-row-mark">{(item.type || 'N').slice(0, 1)}</span>
                        <span>
                          <strong>{item.message || item.type}</strong>
                          <em>{item.actorUsername ? item.actorUsername : 'BIGID'} · {timeAgo(item.createdAt)}</em>
                        </span>
                      </Link>
                    ))}
                    <div className="notes-dropdown-foot">
                      <Link to="/notifications" onClick={() => setOpenNotes(false)}>View all notifications</Link>
                    </div>
                  </div>
                )}
              </div>
            )}
            {user && (
              <div className="account" ref={menuRef}>
                <button className="account-trigger" onClick={() => { setOpenMenu((value) => !value); setOpenNotes(false) }}>
                  <img className="avatar" src={mediaUrl(user.avatarPath)} alt="" />
                  {user.username}
                </button>
                {openMenu && (
                  <div className="menu pop">
                    <Link to="/profile" onClick={() => setOpenMenu(false)}>Profile</Link>
                    <Link to="/messages" onClick={() => setOpenMenu(false)}>Messages</Link>
                    {user.userType === 'ADMIN' && <Link to="/admin" onClick={() => setOpenMenu(false)}>Report queue</Link>}
                    {user.userType === 'ADMIN' && <Link to="/admin/database" onClick={() => setOpenMenu(false)}>Database</Link>}
                    <Link to="/change-password" onClick={() => setOpenMenu(false)}>Change password</Link>
                    <Link to="/change-avatar" onClick={() => setOpenMenu(false)}>Change avatar</Link>
                    <button onClick={() => {
                      setOpenMenu(false)
                      if (typeof Notification === 'undefined') return
                      void Notification.requestPermission().then((permission) => setRemindersOn(permission === 'granted'))
                    }}>{remindersOn ? 'Reminders on' : 'Enable reminders'}</button>
                    <button onClick={() => { setOpenMenu(false); void logout() }}>Sign out</button>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </header>
      <main className="shell" id="main">
        <Routes>
          <Route path="/" element={<FeedPage query={query} onSearch={setSearch} />} />
          <Route path="/posts/:id" element={<PostPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/profile" element={<RequireAuth><ProfilePage /></RequireAuth>} />
          <Route path="/users/:username" element={<UserPostsPage />} />
          <Route path="/notifications" element={<RequireAuth><NotificationsPage /></RequireAuth>} />
          <Route path="/messages" element={<RequireAuth><MessagesPage /></RequireAuth>} />
          <Route path="/notifications/:id" element={<NotificationDetailPage />} />
          <Route path="/change-password" element={<RequireAuth><ChangePasswordPage /></RequireAuth>} />
          <Route path="/change-avatar" element={<RequireAuth><ChangeAvatarPage /></RequireAuth>} />
          <Route path="/admin" element={<RequireAuth><AdminPage /></RequireAuth>} />
          <Route path="/admin/database" element={<RequireAuth><DatabasePage /></RequireAuth>} />
          <Route path="/cities/:location" element={<CityPage />} />
        </Routes>
      </main>
      {helpOpen && (
        <Modal title="Keyboard shortcuts" onClose={() => setHelpOpen(false)}>
          <div className="help-card">
            <p><kbd>/</kbd> Search</p>
            <p><kbd>n</kbd> Create an ID</p>
            <p><kbd>d</kbd> Cycle themes</p>
            <p><kbd>?</kbd> Show this help</p>
            <button className="btn" onClick={() => setHelpOpen(false)}>Close</button>
          </div>
        </Modal>
      )}
      {messagesOpen && <MessagesPanel onClose={() => { setMessagesOpen(false); setUnreadMessages(0) }} />}
      {liveNote && <div className="live-toast">{liveNote}</div>}
      {user && user.onboardingComplete === false && !onboardingDismissed && (
        <Modal title="Welcome to BIGID" onClose={() => void finishOnboarding()}>
          <div className="stack">
            <p>Follow a city, turn on nearby alerts, and publish your first ID from your place.</p>
            <div className="actions">
              <button className="btn" onClick={() => void finishOnboarding()}>Start exploring</button>
              <button className="btn secondary" onClick={() => void finishOnboarding()}>Close</button>
            </div>
          </div>
        </Modal>
      )}
      <footer className="site-footer">
        <div className="site-footer-inner">
          <span>BIGID</span>
          <span>Location-based ideas, events, and conversations.</span>
        </div>
      </footer>
    </div>
  )
}
