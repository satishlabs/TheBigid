import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { api } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { FeedMap, type YouPlace } from '@/components/FeedMap'
import { Pagination } from '@/components/Pagination'
import { PlaceFields, type PlaceValue } from '@/components/PlaceFields'
import { HappeningStrip } from '@/components/HappeningStrip'
import { PostCard } from '@/components/PostCard'
import { CATEGORY_META, TYPE_META } from '@/lib/meta'
import { formatCoord, nearestPlace, resolvePlace, sameCity } from '@/lib/places'
import { useCompose } from '@/context/compose'
import { useAuthDialog } from '@/context/auth-dialog'
import { usePeople } from '@/context/people'
import { useToast } from '@/context/toast'
import type { CityFollow, FeedSort, HeatPoint, MapPoint, PageResponse, PeoplePoint, Post, PostCategory, PostType, SavedView } from '@/types'
import { FEED_SORTS, POST_CATEGORIES, POST_TYPES } from '@/types'

type QuickView = 'all' | 'nearby' | 'events' | 'questions' | 'unanswered'
const PAGE_SIZE = 5

export function FeedPage({ query, onSearch }: { query: string; onSearch?: (value: string) => void }) {
  const { user, loading: authLoading, refresh } = useAuth()
  const { openComposer } = useCompose()
  const { openLogin, openRegister } = useAuthDialog()
  const { openPerson } = usePeople()
  const toast = useToast()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const cityFilter = searchParams.get('city') ?? ''
  const [posts, setPosts] = useState<Post[]>([])
  const [events, setEvents] = useState<Post[]>([])
  const sortParam = searchParams.get('sort')
  const sort: FeedSort = FEED_SORTS.some((item) => item.value === sortParam) ? sortParam as FeedSort : 'recent'
  const [types, setTypes] = useState<PostType[]>([...POST_TYPES])
  const [categories, setCategories] = useState<PostCategory[]>([...POST_CATEGORIES])
  const [includeNsfw, setIncludeNsfw] = useState(false)
  const [toFromOnly, setToFromOnly] = useState(false)
  const [points, setPoints] = useState<MapPoint[]>([])
  const [heat, setHeat] = useState<HeatPoint[]>([])
  const [people, setPeople] = useState<PeoplePoint[]>([])
  const [showHeat, setShowHeat] = useState(false)
  const [nearMe, setNearMe] = useState(false)
  const [quickView, setQuickView] = useState<QuickView>('all')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [page, setPage] = useState(0)
  const [savingPlace, setSavingPlace] = useState(false)
  const [views, setViews] = useState<SavedView[]>([])
  const [cities, setCities] = useState<CityFollow[]>([])
  const [viewName, setViewName] = useState('')
  const [place, setPlace] = useState<PlaceValue>({
    country: user?.country ?? '',
    location: user?.location ?? '',
    latitude: user?.latitude != null ? formatCoord(user.latitude) : '',
    longitude: user?.longitude != null ? formatCoord(user.longitude) : '',
  })
  const home = useMemo(
    () => resolvePlace(user?.location, user?.country, user?.latitude, user?.longitude),
    [user?.location, user?.country, user?.latitude, user?.longitude],
  )
  const startComposer = () => {
    if (!user) return
    openComposer((post) => {
      setPosts((current) => [post, ...current])
      setSelectedId(post.id)
      setPage(0)
    }, home ?? undefined)
  }
  const you: YouPlace | null = useMemo(() => home
    ? { location: home.location, country: home.country, latitude: home.latitude, longitude: home.longitude }
    : null, [home])

  const params = useMemo(() => {
    const search = new URLSearchParams({
      sort,
      page: '0',
      size: '100',
      includeNsfw: String(includeNsfw),
      toFromOnly: String(toFromOnly),
    })
    if (types.length && types.length !== POST_TYPES.length) search.set('types', types.join(','))
    if (categories.length && categories.length !== POST_CATEGORIES.length) search.set('categories', categories.join(','))
    if (query) search.set('q', query)
    return search.toString()
  }, [sort, types, categories, includeNsfw, toFromOnly, query])

  const load = async () => {
    setLoading(true)
    try {
      if (types.length === 0 || categories.length === 0) {
        setPosts([])
      } else {
        const feedPage = await api<PageResponse<Post>>(`/api/v1/posts?${params}`)
        setPosts(feedPage.content)
      }
      const eventPage = await api<PageResponse<Post>>('/api/v1/posts?types=EVENT&sort=recent&page=0&size=8&includeNsfw=false')
      setEvents(eventPage.content)
      setPoints(await api<MapPoint[]>('/api/v1/maps/current'))
      setHeat(await api<HeatPoint[]>('/api/v1/maps/heatmap'))
      setPeople(await api<PeoplePoint[]>('/api/v1/maps/people'))
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load feed')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [params, types.length, categories.length])
  useEffect(() => {
    if (searchParams.get('compose') === '1' && user) {
      startComposer()
      const next = new URLSearchParams(searchParams)
      next.delete('compose')
      setSearchParams(next, { replace: true })
    }
  }, [searchParams, user])
  useEffect(() => {
    if (!user) {
      setViews([])
      setCities([])
      return
    }
    void api<SavedView[]>('/api/v1/users/me/views').then(setViews).catch(() => setViews([]))
    void api<CityFollow[]>('/api/v1/users/me/cities').then(setCities).catch(() => setCities([]))
  }, [user])
  const setSort = (value: FeedSort) => {
    setSearchParams((current) => {
      const next = new URLSearchParams(current)
      if (value === 'recent') next.delete('sort')
      else next.set('sort', value)
      return next
    }, { replace: true })
  }

  useEffect(() => {
    if (authLoading) return
    if (!user && (sort === 'saved' || sort === 'following' || sort === 'myposts')) setSort('recent')
  }, [authLoading, user, sort])
  useEffect(() => { setPage(0) }, [params, types.length, categories.length, nearMe, cityFilter, quickView])

  useEffect(() => {
    setPlace({
      country: user?.country ?? '',
      location: user?.location ?? '',
      latitude: user?.latitude != null ? formatCoord(user.latitude) : (home ? formatCoord(home.latitude) : ''),
      longitude: user?.longitude != null ? formatCoord(user.longitude) : (home ? formatCoord(home.longitude) : ''),
    })
  }, [user, home])

  const toggleType = (type: PostType) => {
    setTypes((current) => current.includes(type) ? current.filter((item) => item !== type) : [...current, type])
  }
  const toggleCategory = (category: PostCategory) => {
    setCategories((current) => current.includes(category) ? current.filter((item) => item !== category) : [...current, category])
  }

  const nearbyPlace = you?.location || cityFilter
  const visiblePosts = posts.filter((post) => {
    if (nearMe && you && !sameCity(post.location, you.location)) return false
    if (cityFilter && !sameCity(post.location, cityFilter)) return false
    if (quickView === 'events' && post.type !== 'EVENT') return false
    if (quickView === 'questions' && post.type !== 'QUESTION') return false
    if (quickView === 'unanswered' && (post.type !== 'QUESTION' || post.commentsCount > 0)) return false
    if (quickView === 'nearby' && nearbyPlace && !sameCity(post.location, nearbyPlace)) return false
    return true
  })
  const visibleIds = new Set(visiblePosts.map((post) => post.id))
  const visiblePoints = points.filter((point) => visibleIds.has(point.postId))
  const totalPages = Math.max(1, Math.ceil(visiblePosts.length / PAGE_SIZE))
  const pagePosts = visiblePosts.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE)
  useEffect(() => { if (page > totalPages - 1) setPage(Math.max(0, totalPages - 1)) }, [page, totalPages])
  const homePeople = you ? people.find((item) => sameCity(item.location, you.location) && item.country === you.country) : undefined
  const nearbyCount = you ? posts.filter((post) => sameCity(post.location, you.location)).length : 0
  const memberTotal = people.reduce((sum, item) => sum + item.count, 0)
  const activeCities = useMemo(() => {
    const counts = new Map<string, { location: string; country: string; count: number }>()
    for (const post of posts) {
      if (!post.location) continue
      const key = `${post.location}|${post.country ?? ''}`
      const current = counts.get(key)
      counts.set(key, { location: post.location, country: post.country ?? '', count: (current?.count ?? 0) + 1 })
    }
    return [...counts.values()].sort((a, b) => b.count - a.count).slice(0, 8)
  }, [posts])
  const placesToExplore = useMemo(
    () => [...people].sort((a, b) => b.count - a.count).slice(0, 8),
    [people],
  )
  const upcoming = [...events]
    .filter((post) => post.eventDate)
    .sort((a, b) => new Date(a.eventDate ?? 0).getTime() - new Date(b.eventDate ?? 0).getTime())
    .slice(0, 4)
  const focusPlace = cityFilter
    ? people.find((item) => sameCity(item.location, cityFilter))
    : null
  const typeCounts = Object.fromEntries(POST_TYPES.map((type) => [type, posts.filter((post) => post.type === type).length])) as Record<PostType, number>

  const setCityFilter = (city: string) => {
    setSearchParams((current) => {
      const next = new URLSearchParams(current)
      if (city) next.set('city', city)
      else next.delete('city')
      return next
    }, { replace: true })
  }

  const showCity = (next: PeoplePoint | string) => {
    const location = typeof next === 'string' ? next : next.location
    setCityFilter(location)
    setNearMe(false)
    setQuickView('all')
    setShowHeat(false)
  }

  const savePlace = async () => {
    if (!user) return
    if (!place.country || !place.location || !place.latitude || !place.longitude) {
      toast('Choose a country and city to pin your location', 'warn')
      return
    }
    setSavingPlace(true)
    try {
      await api('/api/v1/users/me', {
        method: 'PUT',
        body: JSON.stringify({
          email: user.email,
          location: place.location,
          country: place.country,
          latitude: Number(place.latitude),
          longitude: Number(place.longitude),
          dateOfBirth: user.dateOfBirth,
        }),
      })
      await refresh()
      toast('Location saved')
    } catch (err) {
      toast(err instanceof Error ? err.message : 'Could not save location', 'warn')
    } finally {
      setSavingPlace(false)
    }
  }

  const locate = () => {
    if (!navigator.geolocation) {
      toast('Location is not available in this browser', 'warn')
      return
    }
    navigator.geolocation.getCurrentPosition((position) => {
      const nearest = nearestPlace(position.coords.latitude, position.coords.longitude)
      setPlace({
        country: nearest?.country ?? place.country,
        location: nearest?.city ?? place.location,
        latitude: formatCoord(position.coords.latitude),
        longitude: formatCoord(position.coords.longitude),
      })
    }, () => toast('Could not read your location', 'warn'))
  }

  const clearFilters = () => {
    setTypes([...POST_TYPES])
    setCategories([...POST_CATEGORIES])
    setIncludeNsfw(false)
    setToFromOnly(false)
    setNearMe(false)
    setCityFilter('')
    setQuickView('all')
    onSearch?.('')
  }

  return (
    <>
      <section className="card atlas-wide">
        <FeedMap
          wide
          points={visiblePoints}
          heat={heat}
          people={people}
          you={you}
          showHeat={showHeat}
          selectedId={selectedId}
          focus={focusPlace ? { latitude: focusPlace.latitude, longitude: focusPlace.longitude } : null}
          onToggle={setShowHeat}
          onSelect={(id) => navigate(`/posts/${id}`)}
          onCountry={(country) => onSearch?.(country)}
          onPeople={showCity}
          onMember={openPerson}
          onJumpHome={() => { setShowHeat(false); setNearMe(true); setCityFilter(''); setQuickView('nearby') }}
        />
        <div className="home-hero">
          <div>
            <p className="eyebrow light">{user ? `Welcome back, ${user.username}` : 'BIGID atlas'}</p>
            <h1>{you ? `What’s happening around ${you.location}` : 'Discover ideas nearby and worldwide'}</h1>
            <p>{user ? 'Follow a city, join threads, and publish from your place.' : 'Browse by type, tone, and place. Sign in to publish and join conversations.'}</p>
            <div className="hero-stats">
              <div><strong>{visiblePosts.length}</strong><span>IDs in view</span></div>
              <div><strong>{memberTotal}</strong><span>Members mapped</span></div>
              <div><strong>{people.length}</strong><span>Active cities</span></div>
              <div><strong>{upcoming.length}</strong><span>Upcoming events</span></div>
            </div>
          </div>
          <div className="hero-actions">
            {user ? (
              <button className="btn" onClick={startComposer}>Create ID</button>
            ) : (
              <>
                <button className="btn" onClick={openLogin}>Sign in</button>
                <button className="btn secondary" onClick={openRegister}>Create account</button>
              </>
            )}
            {you && (
              <button className={`btn ${nearMe || quickView === 'nearby' ? '' : 'secondary'}`} onClick={() => { setNearMe(true); setQuickView('nearby'); setCityFilter('') }}>
                Near me
              </button>
            )}
          </div>
        </div>
      </section>

      {user && !you && (
        <section className="card location-setup">
          <div>
            <p className="eyebrow">Your place</p>
            <h2>Pin your city to unlock nearby posts</h2>
            <p className="muted">Choose where you are so the map can show your location and how many members share it.</p>
          </div>
          <PlaceFields idPrefix="home" value={place} locating={savingPlace} onChange={setPlace} onLocate={locate} />
          <button className="btn" onClick={() => void savePlace()} disabled={savingPlace}>{savingPlace ? 'Saving...' : 'Save my location'}</button>
        </section>
      )}

      {you && (
        <div className="place-toolbar">
          <div>
            <strong>{you.location}, {you.country}</strong>
            <p className="muted">
              {homePeople ? `${homePeople.count} members share this city` : 'Your city is on the map'}
              {` · ${nearbyCount} ${nearbyCount === 1 ? 'post' : 'posts'} nearby`}
            </p>
          </div>
          <div className="actions">
            <button className={`btn ${nearMe ? '' : 'secondary'}`} onClick={() => { setNearMe((value) => !value); setCityFilter(''); setQuickView(nearMe ? 'all' : 'nearby') }}>
              {nearMe ? 'Showing near me' : 'Near me'}
            </button>
            <button className="btn secondary" onClick={() => { startComposer(); setNearMe(false) }}>Create from here</button>
            {cityFilter && <button className="btn secondary" onClick={() => setCityFilter('')}>Clear city</button>}
            {(cityFilter || you) && (
              <a className="btn secondary" href={`/cities/${encodeURIComponent(cityFilter || you?.location || '')}?country=${encodeURIComponent((cityFilter ? people.find((item) => sameCity(item.location, cityFilter))?.country : you?.country) || '')}`}>
                Open city group
              </a>
            )}
            {user && you && (
              <button className="btn secondary" onClick={() => {
                const followingCity = cities.some((item) => sameCity(item.location, you.location) && item.country === you.country)
                const request = followingCity
                  ? api<CityFollow[]>(`/api/v1/users/me/cities?location=${encodeURIComponent(you.location)}&country=${encodeURIComponent(you.country)}`, { method: 'DELETE' })
                  : api<CityFollow[]>('/api/v1/users/me/cities', { method: 'POST', body: JSON.stringify({ location: you.location, country: you.country }) })
                void request.then((next) => { setCities(next); toast(followingCity ? 'City unfollowed' : 'City followed') })
              }}>
                {cities.some((item) => sameCity(item.location, you.location) && item.country === you.country) ? 'Unfollow city' : 'Follow city'}
              </button>
            )}
          </div>
        </div>
      )}

      <HappeningStrip location={you?.location} country={you?.country} />

      <div className="city-strip" id="city-strip">
        <div className="city-strip-list">
          {people.map((item) => (
            <button key={`${item.location}-${item.country}`} className={`city-chip ${sameCity(cityFilter, item.location) ? 'active' : ''}`} onClick={() => showCity(item)} onDoubleClick={() => { window.location.href = `/cities/${encodeURIComponent(item.location)}?country=${encodeURIComponent(item.country)}` }}>
              <strong>{item.location}</strong>
              <span>{item.country}</span>
              <b>{item.count}</b>
            </button>
          ))}
        </div>
      </div>

      <div className="type-rail home-types">
        {POST_TYPES.map((type) => (
          <button
            key={type}
            className={`type-tile type-${type.toLowerCase()} ${types.includes(type) ? 'active' : ''}`}
            onClick={() => toggleType(type)}
          >
            <strong>{TYPE_META[type].label}</strong>
            <em>{typeCounts[type]}</em>
          </button>
        ))}
      </div>

      <div className="quick-views">
        {([
          ['all', 'All IDs'],
          ['nearby', 'Nearby'],
          ['events', 'Events'],
          ['questions', 'Questions'],
          ['unanswered', 'Unanswered'],
        ] as Array<[QuickView, string]>).map(([value, label]) => (
          <button
            key={value}
            className={`chip ${quickView === value ? 'active' : ''}`}
            onClick={() => {
              if (value === 'nearby' && !nearbyPlace) {
                document.getElementById('city-strip')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
                toast(user ? 'Pin your city to use Nearby' : 'Choose a city to browse nearby posts')
                return
              }
              setQuickView(value)
              if (value === 'nearby') setNearMe(true)
              if (value !== 'nearby') setNearMe(false)
            }}
          >
            {label}
          </button>
        ))}
        {(query || cityFilter || nearMe || quickView !== 'all') && (
          <button className="chip quiet" onClick={clearFilters}>Clear filters</button>
        )}
      </div>

      <div className="layout">
        <aside className="panel filters">
          <div className="filter-actions">
            <button className="btn secondary" onClick={() => { setTypes([...POST_TYPES]); setCategories([...POST_CATEGORIES]); setIncludeNsfw(true); setToFromOnly(false) }}>Select all</button>
            <button className="btn secondary" onClick={clearFilters}>Clear</button>
          </div>
          <h3>Refine</h3>
          <div className="filter-list">
            <label><input type="checkbox" checked={includeNsfw} onChange={(e) => setIncludeNsfw(e.target.checked)} /> Include NSFW</label>
            <label><input type="checkbox" checked={toFromOnly} onChange={(e) => setToFromOnly(e.target.checked)} /> To / From only</label>
            {you && <label><input type="checkbox" checked={nearMe} onChange={() => { setNearMe((value) => !value); setCityFilter(''); setQuickView(nearMe ? 'all' : 'nearby') }} /> Near me</label>}
          </div>
          <h3>Category</h3>
          <div className="chips">
            {POST_CATEGORIES.map((category) => (
              <button
                key={category}
                className={`chip tone-${CATEGORY_META[category].tone} ${categories.includes(category) ? 'active' : ''}`}
                onClick={() => toggleCategory(category)}
              >
                {CATEGORY_META[category].label}
              </button>
            ))}
          </div>
          <div className="place-panel">
            <h3>Places to explore</h3>
            <div className="place-list">
              {placesToExplore.length === 0 && <p className="muted">Cities appear as members join.</p>}
              {placesToExplore.map((place) => (
                <button
                  key={`${place.location}-${place.country}`}
                  className="place-item"
                  onClick={() => setCityFilter(place.location)}
                >
                  <strong>{place.location}</strong>
                  <span>{place.country} · {place.count} {place.count === 1 ? 'member' : 'members'}</span>
                </button>
              ))}
            </div>
          </div>
        </aside>
        <section>
          <div className="feed-controls">
            <div className="control-row">
              <div className="control-block">
                <h3>Feed</h3>
                {query && <span className="chip quiet">Results for “{query}”</span>}
                {cityFilter && <span className="chip quiet">City: {cityFilter}</span>}
                {sort !== 'recent' && <span className="chip quiet">Sort: {FEED_SORTS.find((item) => item.value === sort)?.label}</span>}
                <p className="muted">
                  {user && sort === 'recent' && !query && !cityFilter
                    ? 'Your posts first, then recent posts from others.'
                    : `${visiblePosts.length} ${visiblePosts.length === 1 ? 'ID matches' : 'IDs match'} the current view.`}
                </p>
              </div>
              <div className="control-block sort-block">
                <h3>Sort by</h3>
                <div className="sort-pills" role="tablist" aria-label="Sort feed">
                  {FEED_SORTS.filter((item) => user || !['saved', 'following', 'myposts'].includes(item.value)).map((item) => (
                    <button key={item.value} className={`chip ${sort === item.value ? 'active' : ''}`} onClick={() => setSort(item.value)}>
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>
          {error && <p className="error">{error}</p>}
          {loading && (
            <div className="stack">
              <div className="card skeleton" />
              <div className="card skeleton" />
            </div>
          )}
          {!loading && visiblePosts.length === 0 && (
            <div className="card empty">
              <h2>No posts match these filters</h2>
              <p>Try another city, clear filters, or create a new ID.</p>
              <button className="btn" onClick={clearFilters}>Clear filters</button>
            </div>
          )}
          {!loading && pagePosts.map((post) => (
            <PostCard
              key={post.id}
              post={post}
              highlighted={selectedId === post.id}
              onFocus={() => setSelectedId(post.id)}
              onChange={(updated) => setPosts((current) => current.map((item) => item.id === updated.id ? updated : item))}
              onDeleted={(id) => setPosts((current) => current.filter((item) => item.id !== id))}
            />
          ))}
          {!loading && (
            <Pagination page={page} totalPages={totalPages} totalElements={visiblePosts.length} onChange={setPage} />
          )}
        </section>
        <aside className="map-sticky side-rail">
          {user && (
            <section className="card insight-card saved-tools">
              <div className="insight-head">
                <h3>Saved searches and cities</h3>
              </div>
              <div className="saved-tools-form">
                <input value={viewName} onChange={(e) => setViewName(e.target.value)} placeholder="Name this search" />
                <button className="btn secondary" onClick={() => {
                  const name = viewName.trim() || query || cityFilter || 'Current view'
                  const queryString = searchParams.toString()
                  void api<SavedView>('/api/v1/users/me/views', { method: 'POST', body: JSON.stringify({ name, queryString: queryString || 'sort=recent' }) }).then((saved) => {
                    setViews((current) => [saved, ...current])
                    setViewName('')
                    toast('Search saved')
                  })
                }}>Save this search</button>
              </div>
              <div className="chips">
                {views.map((view) => (
                  <span className="chip quiet saved-chip" key={view.id}>
                    <button className="linkish" onClick={() => setSearchParams(new URLSearchParams(view.queryString))}>{view.name}</button>
                    <button className="linkish" onClick={() => void api(`/api/v1/users/me/views/${view.id}`, { method: 'DELETE' }).then(() => setViews((current) => current.filter((item) => item.id !== view.id)))}>×</button>
                  </span>
                ))}
                {cities.map((city) => (
                  <button key={`${city.location}-${city.country}`} className="chip" onClick={() => setCityFilter(city.location)}>
                    {city.location}
                  </button>
                ))}
                {views.length === 0 && cities.length === 0 && <p className="muted">Save a search or follow a city to pin it here.</p>}
              </div>
            </section>
          )}
          <section className="card insight-card">
            <div className="insight-head">
              <h3>Upcoming events</h3>
              <button className="linkish" onClick={() => { setQuickView('events'); setTypes(['EVENT']) }}>See all</button>
            </div>
            {upcoming.length === 0 && <p className="muted">No dated events yet.</p>}
            {upcoming.map((event) => (
              <button key={event.id} className="event-row" onClick={() => navigate(`/posts/${event.id}`)}>
                <strong>{event.title}</strong>
                <span>{event.location} · {event.eventDate ? new Date(event.eventDate).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' }) : 'Date TBA'}</span>
              </button>
            ))}
          </section>
          <section className="card insight-card">
            <div className="insight-head">
              <h3>Active cities</h3>
              <span className="muted">From this feed</span>
            </div>
            <div className="chips">
              {activeCities.length === 0 && <p className="muted">Cities appear as people publish.</p>}
              {activeCities.map((city) => (
                <button key={`${city.location}-${city.country}`} className="chip quiet" onClick={() => setCityFilter(city.location)}>
                  {city.location} · {city.count}
                </button>
              ))}
            </div>
          </section>
        </aside>
      </div>
    </>
  )
}
