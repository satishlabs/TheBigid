import { useState, type FormEvent } from 'react'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { PasswordField } from './PasswordField'
import { PlaceFields } from './PlaceFields'
import { useToast } from '@/context/toast'

type FieldErrors = Partial<Record<'username' | 'email' | 'password' | 'passwordConfirm' | 'dateOfBirth' | 'location' | 'country' | 'latitude' | 'longitude', string>>

function ageOn(dateOfBirth: string) {
  const born = new Date(dateOfBirth)
  if (Number.isNaN(born.getTime())) return 0
  const today = new Date()
  let age = today.getFullYear() - born.getFullYear()
  const month = today.getMonth() - born.getMonth()
  if (month < 0 || (month === 0 && today.getDate() < born.getDate())) age -= 1
  return age
}

export function RegisterForm({ onSuccess, onSwitch }: { onSuccess: () => void; onSwitch: () => void }) {
  const { register } = useAuth()
  const toast = useToast()
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [form, setForm] = useState({
    username: '',
    password: '',
    passwordConfirm: '',
    email: '',
    dateOfBirth: '',
    location: '',
    country: '',
    latitude: '',
    longitude: '',
    avatarPath: '',
  })

  const upload = async (file?: File) => {
    if (!file) return
    const data = new FormData()
    data.append('file', file)
    const result = await api<{ path: string }>('/api/v1/uploads', { method: 'POST', body: data })
    setForm((current) => ({ ...current, avatarPath: result.path }))
    toast('Avatar attached')
  }

  const validate = () => {
    const next: FieldErrors = {}
    if (!/^[A-Za-z0-9_]{3,32}$/.test(form.username.trim())) next.username = 'Use 3-32 letters, numbers, or underscore'
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) next.email = 'Enter a valid email'
    if (form.password.length < 8 || !/[A-Za-z]/.test(form.password) || !/\d/.test(form.password)) {
      next.password = 'Use at least 8 characters with a letter and a number'
    }
    if (form.password !== form.passwordConfirm) next.passwordConfirm = 'Passwords do not match'
    if (!form.dateOfBirth) next.dateOfBirth = 'Date of birth is required'
    else if (ageOn(form.dateOfBirth) < 13) next.dateOfBirth = 'You must be at least 13 years old'
    if (!form.location.trim()) next.location = 'City is required'
    if (!form.country) next.country = 'Country is required'
    const lat = Number(form.latitude)
    const lng = Number(form.longitude)
    if (!form.latitude || Number.isNaN(lat) || lat < -90 || lat > 90) next.latitude = 'Latitude is required'
    if (!form.longitude || Number.isNaN(lng) || lng < -180 || lng > 180) next.longitude = 'Longitude is required'
    setFieldErrors(next)
    return Object.keys(next).length === 0
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!validate()) {
      setError('Please fix the highlighted fields')
      return
    }
    try {
      await register({
        ...form,
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
      })
      toast('Account created')
      onSuccess()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Registration failed')
    }
  }

  return (
    <div className="auth-modal">
      <section className="auth-modal-brand">
        <p className="eyebrow light">New here</p>
        <h3>Join BIGID</h3>
        <p>Create an account to post from your location, follow threads, and receive notifications when conversations move.</p>
      </section>
      <form className="stack auth-register" onSubmit={(e) => void submit(e)} noValidate>
        <p className="muted">Required fields are marked with an asterisk.</p>
        <div className="auth-register-grid">
          <div className="field">
            <label htmlFor="reg-username">Username *</label>
            <input id="reg-username" required minLength={3} maxLength={32} value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} />
            {fieldErrors.username && <small className="error">{fieldErrors.username}</small>}
          </div>
          <div className="field">
            <label htmlFor="reg-email">Email *</label>
            <input id="reg-email" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            {fieldErrors.email && <small className="error">{fieldErrors.email}</small>}
          </div>
        </div>
        <div className="auth-register-grid">
          <PasswordField id="reg-password" label="Password *" required value={form.password} onChange={(password) => setForm({ ...form, password })} showStrength error={fieldErrors.password} />
          <PasswordField id="reg-confirm" label="Confirm password *" required value={form.passwordConfirm} onChange={(passwordConfirm) => setForm({ ...form, passwordConfirm })} error={fieldErrors.passwordConfirm} />
        </div>
        {form.passwordConfirm && (
          <p className={form.password === form.passwordConfirm ? 'success' : 'error'}>
            {form.password === form.passwordConfirm ? 'Passwords match' : 'Passwords do not match'}
          </p>
        )}
        <div className="field">
          <label htmlFor="reg-dob">Date of birth *</label>
          <input id="reg-dob" type="date" required value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} />
          {fieldErrors.dateOfBirth && <small className="error">{fieldErrors.dateOfBirth}</small>}
        </div>
        <PlaceFields
          idPrefix="reg"
          value={{ country: form.country, location: form.location, latitude: form.latitude, longitude: form.longitude }}
          errors={fieldErrors}
          onChange={(place) => setForm({ ...form, ...place })}
        />
        <div className="field">
          <label htmlFor="reg-avatar">Avatar</label>
          <input id="reg-avatar" type="file" accept="image/*" onChange={(e) => void upload(e.target.files?.[0])} />
        </div>
        {form.avatarPath && <img className="avatar lg" src={mediaUrl(form.avatarPath)} alt="" />}
        {error && <p className="error">{error}</p>}
        <button className="btn">Create account</button>
        <button type="button" className="linkish" onClick={onSwitch}>Already registered? Log in</button>
      </form>
    </div>
  )
}
