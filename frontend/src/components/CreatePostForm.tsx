import { useEffect, useState, type FormEvent } from 'react'
import { api, mediaUrl } from '@/lib/api'
import { PlaceFields } from './PlaceFields'
import { PlacePreviewMap } from './FeedMap'
import { CATEGORY_META, TYPE_META, firstUrl } from '@/lib/meta'
import { formatCoord, nearestPlace } from '@/lib/places'
import { useToast } from '@/context/toast'
import type { Post, PostCategory, PostType } from '@/types'
import { POST_CATEGORIES, POST_TYPES } from '@/types'

type FieldErrors = Partial<Record<'title' | 'body' | 'eventDate' | 'imagePath' | 'category' | 'userInputCategory' | 'location' | 'country' | 'latitude' | 'longitude', string>>

function toLocalInput(value?: string) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const pad = (part: number) => String(part).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function CreatePostForm({
  onCreated,
  onCancel,
  initialPlace,
  editing,
}: {
  onCreated: (post: Post) => void
  onCancel: () => void
  initialPlace?: { location?: string; country?: string; latitude?: number; longitude?: number }
  editing?: Post
}) {
  const toast = useToast()
  const [step, setStep] = useState(1)
  const [error, setError] = useState('')
  const [aiBusy, setAiBusy] = useState(false)
  const [aiNote, setAiNote] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [locating, setLocating] = useState(false)
  const [form, setForm] = useState({
    title: '',
    body: '',
    type: 'GENERAL' as PostType,
    category: 'CASUAL' as PostCategory,
    userInputCategory: '',
    location: initialPlace?.location ?? '',
    country: initialPlace?.country ?? '',
    latitude: initialPlace?.latitude != null ? formatCoord(initialPlace.latitude) : '',
    longitude: initialPlace?.longitude != null ? formatCoord(initialPlace.longitude) : '',
    toField: '',
    fromField: '',
    eventDate: '',
    anonymous: false,
    nsfw: false,
    privatePost: false,
    imagePath: editing?.imagePath ?? '',
  })

  useEffect(() => {
    if (editing) {
      setForm({
        title: editing.title ?? '',
        body: editing.body ?? '',
        type: editing.type,
        category: editing.category,
        userInputCategory: editing.userInputCategory ?? '',
        location: editing.location ?? '',
        country: editing.country ?? '',
        latitude: editing.latitude != null ? formatCoord(editing.latitude) : '',
        longitude: editing.longitude != null ? formatCoord(editing.longitude) : '',
        toField: editing.toField ?? '',
        fromField: editing.fromField ?? '',
        eventDate: toLocalInput(editing.eventDate),
        anonymous: editing.anonymous,
        nsfw: editing.nsfw,
        privatePost: Boolean(editing.privatePost),
        imagePath: editing.imagePath ?? '',
      })
      return
    }
    void api<{ payload: string }>('/api/v1/users/me/draft').then((draft) => {
      if (!draft.payload || draft.payload === '{}') return
      try {
        const parsed = JSON.parse(draft.payload) as Partial<typeof form>
        setForm((current) => ({ ...current, ...parsed }))
        toast('Draft restored')
      } catch {
        // Ignore a malformed draft.
      }
    }).catch(() => undefined)
  }, [editing])

  const improveWithAi = async () => {
    if (!form.title.trim() && !form.body.trim()) {
      setError('Add a title or details before using AI')
      return
    }
    setAiBusy(true)
    setError('')
    try {
      const result = await api<{ title?: string; body?: string; source?: string }>('/api/v1/ai/assist', {
        method: 'POST',
        body: JSON.stringify({ action: 'COMPOSE', title: form.title, body: form.body, type: form.type }),
      })
      setForm((current) => ({
        ...current,
        title: result.title || current.title,
        body: result.body || current.body,
      }))
      setAiNote(result.source === 'model' ? 'AI model suggestions applied' : 'BIGID Assist suggestions applied')
      toast('Draft improved')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'AI assist failed')
    } finally {
      setAiBusy(false)
    }
  }

  const upload = async (file?: File) => {
    if (!file) return
    const data = new FormData()
    data.append('file', file)
    const result = await api<{ path: string }>('/api/v1/uploads', { method: 'POST', body: data })
    setForm((current) => ({ ...current, imagePath: result.path }))
    toast('Image attached')
  }

  const locate = () => {
    if (!navigator.geolocation) {
      setError('Location is not available in this browser')
      return
    }
    setLocating(true)
    navigator.geolocation.getCurrentPosition(
      (position) => {
        const latitude = formatCoord(position.coords.latitude)
        const longitude = formatCoord(position.coords.longitude)
        const nearest = nearestPlace(position.coords.latitude, position.coords.longitude)
        setForm((current) => ({
          ...current,
          country: nearest?.country ?? current.country,
          location: nearest?.city ?? current.location,
          latitude,
          longitude,
        }))
        setLocating(false)
        toast('Pinned your current location')
      },
      () => {
        setLocating(false)
        setError('Could not read your location')
      },
    )
  }

  const validateStep = (currentStep: number) => {
    const next: FieldErrors = {}
    if (currentStep === 1) {
      if (form.title.trim().length < 3) next.title = 'Title must be at least 3 characters'
      if (form.body.trim().length < 8) next.body = 'Details must be at least 8 characters'
      if (form.type === 'EVENT' && !form.eventDate) next.eventDate = 'Event date is required'
      if (form.type === 'VISUAL' && !form.imagePath) next.imagePath = 'A photo is required for a visual ID'
      if (form.type === 'LINK' && !firstUrl(form.body) && !firstUrl(form.title)) next.body = 'Include a URL that starts with http:// or https://'
    }
    if (currentStep === 2) {
      if (!form.category) next.category = 'Category is required'
      if (form.category === '____' && !form.userInputCategory.trim()) next.userInputCategory = 'Custom category is required'
      if (!form.location.trim()) next.location = 'City is required'
      if (!form.country) next.country = 'Country is required'
      const lat = Number(form.latitude)
      const lng = Number(form.longitude)
      if (!form.latitude || Number.isNaN(lat) || lat < -90 || lat > 90) next.latitude = 'Enter a latitude between -90 and 90'
      if (!form.longitude || Number.isNaN(lng) || lng < -180 || lng > 180) next.longitude = 'Enter a longitude between -180 and 180'
    }
    setFieldErrors(next)
    if (Object.keys(next).length) {
      setError('Please fix the highlighted fields')
      return false
    }
    setError('')
    return true
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!validateStep(1) || !validateStep(2)) return
    try {
      const payload = {
        ...form,
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
        eventDate: form.eventDate ? new Date(form.eventDate).toISOString() : null,
      }
      const post = await api<Post>(editing ? `/api/v1/posts/${editing.id}` : '/api/v1/posts', {
        method: editing ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      })
      toast(editing ? 'ID updated' : `${TYPE_META[post.type].label} published`)
      onCreated(post)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not publish')
    }
  }

  return (
    <form className={`card stack composer type-${form.type.toLowerCase()}`} onSubmit={(e) => void submit(e)} noValidate>
      <div>
        <h2 className="composer-title">{editing ? 'Edit ID' : TYPE_META[form.type].verb}</h2>
        <p className="muted">Required fields are marked with an asterisk. Choose a type, then complete the matching details.</p>
      </div>
      <div className="field">
        <label htmlFor="post-type">Type *</label>
        <select id="post-type" required value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value as PostType })}>
          {POST_TYPES.map((type) => <option key={type} value={type}>{TYPE_META[type].label}</option>)}
        </select>
      </div>
      <div className="type-rail compact">
        {POST_TYPES.map((type) => (
          <button
            key={type}
            type="button"
            className={`type-tile type-${type.toLowerCase()} ${form.type === type ? 'active' : ''}`}
            onClick={() => setForm({ ...form, type })}
          >
            <strong>{TYPE_META[type].label}</strong>
            <span>{TYPE_META[type].hint}</span>
          </button>
        ))}
      </div>
      <div className="stepper" aria-hidden="true">
        <div className={`step ${step >= 1 ? 'active' : ''}`} />
        <div className={`step ${step >= 2 ? 'active' : ''}`} />
        <div className={`step ${step >= 3 ? 'active' : ''}`} />
      </div>
      {step === 1 && (
        <>
          <div className="field">
            <label htmlFor="post-title">{form.type === 'QUESTION' ? 'Your question *' : 'Title *'}</label>
            <input id="post-title" required minLength={3} maxLength={120} placeholder={form.type === 'QUESTION' ? 'What do you want to know?' : 'A clear headline'} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
            {fieldErrors.title && <small className="error">{fieldErrors.title}</small>}
          </div>
          <div className="field">
            <label htmlFor="post-body">{form.type === 'LINK' ? 'Why this link matters *' : 'Details *'}</label>
            <textarea id="post-body" required minLength={8} placeholder={form.type === 'LINK' ? 'Paste a URL and a short note' : 'What should people know?'} rows={4} value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
            {fieldErrors.body && <small className="error">{fieldErrors.body}</small>}
          </div>
          <div className="ai-assist">
            <button type="button" className="btn secondary" disabled={aiBusy} onClick={() => void improveWithAi()}>
              {aiBusy ? 'Improving...' : 'Improve with AI'}
            </button>
            <p className="muted">{aiNote || 'Polish the headline and details before you continue.'}</p>
          </div>
          {form.type === 'EVENT' && (
            <div className="field">
              <label htmlFor="post-event">Event date *</label>
              <input id="post-event" type="datetime-local" required value={form.eventDate} onChange={(e) => setForm({ ...form, eventDate: e.target.value })} />
              {fieldErrors.eventDate && <small className="error">{fieldErrors.eventDate}</small>}
            </div>
          )}
          <div className="field">
            <label htmlFor="post-image">{form.type === 'VISUAL' ? 'Photo *' : 'Image'}</label>
            <input id="post-image" type="file" accept="image/*" required={form.type === 'VISUAL'} onChange={(e) => void upload(e.target.files?.[0])} />
            {fieldErrors.imagePath && <small className="error">{fieldErrors.imagePath}</small>}
          </div>
          {form.imagePath && <img className="post-image" src={mediaUrl(form.imagePath)} alt="" />}
          <button type="button" className="btn" onClick={() => { if (validateStep(1)) setStep(2) }}>Continue</button>
        </>
      )}
      {step === 2 && (
        <>
          <div className="field">
            <label htmlFor="post-category">Category *</label>
            <select id="post-category" required value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as PostCategory })}>
              {POST_CATEGORIES.map((category) => <option key={category} value={category}>{CATEGORY_META[category].label}</option>)}
            </select>
            {fieldErrors.category && <small className="error">{fieldErrors.category}</small>}
          </div>
          <div className="chips">
            {POST_CATEGORIES.map((category) => (
              <button
                key={category}
                type="button"
                className={`chip tone-${CATEGORY_META[category].tone} ${form.category === category ? 'active' : ''}`}
                onClick={() => setForm({ ...form, category })}
              >
                {CATEGORY_META[category].label}
              </button>
            ))}
          </div>
          {form.category === '____' && (
            <div className="field">
              <label htmlFor="custom-category">Custom category *</label>
              <input id="custom-category" required value={form.userInputCategory} onChange={(e) => setForm({ ...form, userInputCategory: e.target.value })} />
              {fieldErrors.userInputCategory && <small className="error">{fieldErrors.userInputCategory}</small>}
            </div>
          )}
          <PlaceFields
            idPrefix="post"
            value={{ country: form.country, location: form.location, latitude: form.latitude, longitude: form.longitude }}
            errors={fieldErrors}
            locating={locating}
            onChange={(place) => setForm({ ...form, ...place })}
            onLocate={locate}
          />
          <PlacePreviewMap latitude={form.latitude} longitude={form.longitude} label={[form.location, form.country].filter(Boolean).join(', ')} />
          <div className="actions">
            <button type="button" className="btn secondary" onClick={() => setStep(1)}>Back</button>
            <button type="button" className="btn" onClick={() => { if (validateStep(2)) setStep(3) }}>Preview</button>
          </div>
        </>
      )}
      {step === 3 && (
        <>
          <div className="preview-card">
            <span className={`chip type-chip type-${form.type.toLowerCase()}`}>{TYPE_META[form.type].label}</span>
            <h3>{form.title || 'Untitled ID'}</h3>
            <p>{form.body || 'No details yet.'}</p>
            <p className="muted">{form.location || 'No place'} · {CATEGORY_META[form.category].label} · {form.privatePost ? 'Private' : 'Public'}</p>
          </div>
          <fieldset className="visibility-row">
            <legend>Who can see this ID</legend>
            <label className="check-row">
              <input type="radio" name="post-visibility" checked={!form.privatePost} onChange={() => setForm({ ...form, privatePost: false })} />
              Public — anyone can find and open this ID
            </label>
            <label className="check-row">
              <input type="radio" name="post-visibility" checked={form.privatePost} onChange={() => setForm({ ...form, privatePost: true })} />
              Private — only you can open this ID
            </label>
          </fieldset>
          <div className="field">
            <label htmlFor="post-to">To</label>
            <input id="post-to" value={form.toField} onChange={(e) => setForm({ ...form, toField: e.target.value })} />
          </div>
          <div className="field">
            <label htmlFor="post-from">From</label>
            <input id="post-from" value={form.fromField} onChange={(e) => setForm({ ...form, fromField: e.target.value })} />
          </div>
          <label className="check-row"><input type="checkbox" checked={form.anonymous} onChange={(e) => setForm({ ...form, anonymous: e.target.checked })} /> Post anonymously</label>
          <label className="check-row"><input type="checkbox" checked={form.nsfw} onChange={(e) => setForm({ ...form, nsfw: e.target.checked })} /> Mark as NSFW</label>
          <div className="actions">
            <button type="button" className="btn secondary" onClick={() => setStep(2)}>Back</button>
            {!editing && (
              <button type="button" className="btn secondary" onClick={() => {
                void api('/api/v1/users/me/draft', { method: 'PUT', body: JSON.stringify({ payload: JSON.stringify(form) }) }).then(() => toast('Draft saved'))
              }}>Save draft</button>
            )}
            <button className="btn" type="submit">{editing ? 'Save changes' : 'Publish'}</button>
            <button type="button" className="btn secondary" onClick={onCancel}>Cancel</button>
          </div>
        </>
      )}
      {error && <p className="error">{error}</p>}
    </form>
  )
}
