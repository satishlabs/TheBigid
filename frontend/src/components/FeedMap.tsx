import { useEffect, useMemo } from 'react'
import L from 'leaflet'
import { CircleMarker, MapContainer, Marker, Popup, TileLayer, useMap } from 'react-leaflet'
import { TYPE_META } from '@/lib/meta'
import { countryPlace } from '@/lib/places'
import type { HeatPoint, MapPoint, PeoplePoint, PostType } from '@/types'

const TYPE_COLORS: Record<PostType, string> = {
  GENERAL: '#9f1d16',
  EVENT: '#1f6f8b',
  VISUAL: '#5b4b8a',
  QUESTION: '#c4841d',
  LINK: '#1f7a45',
}

export interface YouPlace {
  location: string
  country: string
  latitude: number
  longitude: number
}

export function FeedMap({
  points,
  heat,
  people,
  you,
  showHeat,
  selectedId,
  onToggle,
  onSelect,
  onCountry,
  onPeople,
  onMember,
  onJumpHome,
  focus,
  wide = false,
}: {
  points: MapPoint[]
  heat: HeatPoint[]
  people: PeoplePoint[]
  you?: YouPlace | null
  showHeat: boolean
  selectedId?: number | null
  onToggle: (value: boolean) => void
  onSelect?: (postId: number) => void
  onCountry?: (country: string) => void
  onPeople?: (place: PeoplePoint) => void
  onMember?: (username: string) => void
  onJumpHome?: () => void
  focus?: { latitude: number; longitude: number } | null
  wide?: boolean
}) {
  const max = Math.max(1, ...heat.map((item) => item.count))
  const peopleMax = Math.max(1, ...people.map((item) => item.count))
  const selected = points.find((point) => point.postId === selectedId)
  const heatMarkers = useMemo(() => heat.flatMap((item) => {
    const place = countryPlace(item.country)
    return place ? [{ ...item, latitude: place.latitude, longitude: place.longitude }] : []
  }), [heat])
  const homePeople = you
    ? people.find((item) => item.location.toLowerCase() === you.location.toLowerCase() && item.country === you.country)
      ?? people.find((item) => item.country === you.country && Math.abs(item.latitude - you.latitude) < 0.2)
    : undefined

  const mapHead = (
      <div className="map-card-head">
        <div>
          {!wide && <p className="eyebrow">Atlas</p>}
          {!wide && <h3>Places</h3>}
          <p className="muted map-meta">
            {showHeat
              ? `${heat.length} ${heat.length === 1 ? 'country' : 'countries'} with activity`
              : `${points.length} pinned ${points.length === 1 ? 'post' : 'posts'} · ${people.reduce((sum, item) => sum + item.count, 0)} members`}
            {you ? ` · You are in ${you.location}` : ''}
            {selected ? ` · ${selected.location || selected.country}` : ''}
          </p>
        </div>
        <div className="map-tabs">
          <button className={`chip ${!showHeat ? 'active' : ''}`} onClick={() => onToggle(false)}>Map</button>
          <button className={`chip ${showHeat ? 'active' : ''}`} onClick={() => onToggle(true)}>Heatmap</button>
        </div>
      </div>
  )
  const youBar = you && (
        <div className="you-bar">
          <div>
            <strong>You are here</strong>
            <p>{you.location}, {you.country}{homePeople ? ` · ${homePeople.count} ${homePeople.count === 1 ? 'member' : 'members'} in this city` : ''}</p>
          </div>
          <button className="btn secondary" type="button" onClick={() => onJumpHome?.()}>Jump to my city</button>
        </div>
  )
  const mapCanvas = (
      <div className="map">
        <MapContainer center={you ? [you.latitude, you.longitude] : [20, 12]} zoom={you ? 11 : 2} scrollWheelZoom className="map-canvas">
          <InvalidateSize />
          <TileLayer
            attribution='Tiles &copy; Esri &mdash; Esri, DeLorme, NAVTEQ'
            url="https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}"
          />
          <FitPlaces
            points={showHeat ? heatMarkers : [...points, ...people, ...(you ? [you] : [])]}
            selected={selected}
            you={you}
            focus={focus}
          />
          {showHeat
            ? heatMarkers.map((item) => (
              <CircleMarker
                key={item.country}
                center={[item.latitude, item.longitude]}
                radius={10 + (item.count / max) * 16}
                pathOptions={{ color: '#173044', weight: 1, fillColor: '#9f1d16', fillOpacity: 0.28 + (item.count / max) * 0.4 }}
                eventHandlers={{ click: () => onCountry?.(item.country) }}
              >
                <Popup>
                  <strong>{item.country}</strong>
                  <div>{item.count} posts</div>
                </Popup>
              </CircleMarker>
            ))
            : (
              <>
                {people.map((place) => (
                  <Marker
                    key={`${place.location}-${place.country}`}
                    position={[place.latitude, place.longitude]}
                    icon={peopleIcon(place.count, peopleMax)}
                    eventHandlers={{ click: () => onPeople?.(place) }}
                    zIndexOffset={200}
                  >
                    <Popup>
                      <div className="map-popup">
                        <strong>{place.location}, {place.country}</strong>
                        <p>{place.count} {place.count === 1 ? 'member lives' : 'members live'} here</p>
                        <div className="member-chips">
                          {place.members.map((name) => (
                            <button key={name} type="button" className="member-chip" onClick={() => onMember?.(name)}>{name}</button>
                          ))}
                        </div>
                        <button className="linkish" onClick={() => onPeople?.(place)}>Show posts from this city</button>
                      </div>
                    </Popup>
                  </Marker>
                ))}
                {points.map((point) => (
                  <Marker
                    key={point.postId}
                    position={[point.latitude, point.longitude]}
                    icon={pinIcon(point.type, selectedId === point.postId)}
                    eventHandlers={{ click: () => onSelect?.(point.postId) }}
                    opacity={selectedId && selectedId !== point.postId ? 0.55 : 1}
                    zIndexOffset={selectedId === point.postId ? 600 : 0}
                  >
                    <Popup>
                      <div className="map-popup">
                        <span className={`chip type-chip type-${point.type.toLowerCase()}`}>{TYPE_META[point.type].label}</span>
                        <strong>{point.title || TYPE_META[point.type].label}</strong>
                        <p>{[point.location, point.country].filter(Boolean).join(', ')}</p>
                        <button className="linkish" onClick={() => onSelect?.(point.postId)}>Open in feed</button>
                      </div>
                    </Popup>
                  </Marker>
                ))}
                {you && (
                  <Marker position={[you.latitude + 0.045, you.longitude + 0.038]} icon={youIcon()} zIndexOffset={800}>
                    <Popup>
                      <div className="map-popup">
                        <strong>You are here</strong>
                        <p>{you.location}, {you.country}</p>
                      </div>
                    </Popup>
                  </Marker>
                )}
              </>
            )}
        </MapContainer>
      </div>
  )

  return (
    <div className={`map-card ${wide ? 'map-card-wide' : 'card'}`}>
      {wide ? mapCanvas : (
        <>
          {mapHead}
          {youBar}
          {mapCanvas}
        </>
      )}
      {wide && (
        <>
          {mapHead}
          {youBar}
        </>
      )}
      {!showHeat && (
        <div className="map-legend">
          {(Object.keys(TYPE_META) as PostType[]).map((type) => (
            <span key={type}><i style={{ background: TYPE_COLORS[type] }} />{TYPE_META[type].label}</span>
          ))}
          <span><i className="legend-people" />Members</span>
          {you && <span><i className="legend-you" />You</span>}
        </div>
      )}
      {!wide && !showHeat && people.length > 0 && (
        <div className="people-list">
          {people.map((place) => (
            <button key={`${place.location}-${place.country}`} className="heat-row people-row" onClick={() => onPeople?.(place)}>
              <span>{place.location}, {place.country}</span>
              <span className="heat-bar"><i style={{ width: `${(place.count / peopleMax) * 100}%` }} /></span>
              <strong>{place.count}</strong>
            </button>
          ))}
        </div>
      )}
      {!wide && showHeat && (
        <div className="heat-list">
          {heat.length === 0 && <p className="muted">No country activity yet.</p>}
          {heat.map((item) => (
            <button key={item.country} className="heat-row" onClick={() => onCountry?.(item.country)}>
              <span>{item.country}</span>
              <span className="heat-bar"><i style={{ width: `${(item.count / max) * 100}%` }} /></span>
              <strong>{item.count}</strong>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

export function PlacePreviewMap({ latitude, longitude, label }: { latitude: string; longitude: string; label?: string }) {
  const lat = Number(latitude)
  const lng = Number(longitude)
  if (!latitude || !longitude || Number.isNaN(lat) || Number.isNaN(lng)) return null
  return (
    <div className="place-preview">
      <MapContainer center={[lat, lng]} zoom={11} scrollWheelZoom={false} className="map-canvas" key={`${lat},${lng}`}>
        <TileLayer
          attribution='Tiles &copy; Esri &mdash; Esri, DeLorme, NAVTEQ'
          url="https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}"
        />
        <Marker position={[lat, lng]} icon={pinIcon('GENERAL', true)}>
          {label && <Popup>{label}</Popup>}
        </Marker>
      </MapContainer>
    </div>
  )
}

function InvalidateSize() {
  const map = useMap()
  useEffect(() => {
    const refresh = () => map.invalidateSize()
    const id = window.setTimeout(refresh, 60)
    window.addEventListener('resize', refresh)
    return () => {
      window.clearTimeout(id)
      window.removeEventListener('resize', refresh)
    }
  }, [map])
  return null
}

function FitPlaces({
  points,
  selected,
  you,
  focus,
}: {
  points: Array<{ latitude: number; longitude: number; postId?: number }>
  selected?: MapPoint
  you?: YouPlace | null
  focus?: { latitude: number; longitude: number } | null
}) {
  const map = useMap()
  const signature = points.map((point) => `${point.latitude},${point.longitude}`).join('|')
  const youLat = you?.latitude
  const youLng = you?.longitude
  const focusLat = focus?.latitude
  const focusLng = focus?.longitude

  useEffect(() => {
    if (selected) {
      map.flyTo([selected.latitude, selected.longitude], Math.max(map.getZoom(), 11), { duration: 0.6 })
      return
    }
    if (focusLat != null && focusLng != null) {
      map.flyTo([focusLat, focusLng], 11, { duration: 0.6 })
      return
    }
    if (youLat != null && youLng != null) {
      map.flyTo([youLat, youLng], 11, { duration: 0.7 })
      return
    }
    if (points.length === 0) {
      map.setView([20, 12], 2)
      return
    }
    if (points.length === 1) {
      map.setView([points[0].latitude, points[0].longitude], 10)
      return
    }
    map.fitBounds(L.latLngBounds(points.map((point) => [point.latitude, point.longitude])).pad(0.25), { maxZoom: 11 })
  }, [map, selected, signature, points, youLat, youLng, focusLat, focusLng])

  return null
}

function pinIcon(type: PostType, selected: boolean) {
  return L.divIcon({
    className: `map-pin map-pin-${type.toLowerCase()} ${selected ? 'selected' : ''}`,
    html: '<span></span>',
    iconSize: [18, 18],
    iconAnchor: [9, 9],
    popupAnchor: [0, -10],
  })
}

function peopleIcon(count: number, max: number) {
  const size = 28 + Math.round((count / max) * 10)
  return L.divIcon({
    className: 'people-pin',
    html: `<span>${count}</span>`,
    iconSize: [size, size],
    iconAnchor: [size / 2, size / 2],
    popupAnchor: [0, -size / 2],
  })
}

function youIcon() {
  return L.divIcon({
    className: 'you-pin',
    html: '<span>You</span>',
    iconSize: [42, 42],
    iconAnchor: [21, 21],
    popupAnchor: [0, -18],
  })
}
