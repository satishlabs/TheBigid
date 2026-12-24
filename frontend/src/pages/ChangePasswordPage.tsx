import { useState, type FormEvent } from 'react'
import { api } from '@/lib/api'
import { PasswordField } from '@/components/PasswordField'
import { useToast } from '@/context/toast'

export function ChangePasswordPage() {
  const toast = useToast()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    try {
      await api('/api/v1/users/me/password', { method: 'PUT', body: JSON.stringify({ currentPassword, newPassword }) })
      setMessage('Password updated')
      setError('')
      toast('Password updated')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not change password')
    }
  }

  return (
    <form className="card auth-box stack" onSubmit={(e) => void submit(e)} style={{ maxWidth: 480, margin: '12px auto' }}>
      <div>
        <h2>Change password</h2>
        <p className="muted">Use a password you do not use on other sites.</p>
      </div>
      <PasswordField id="current-password" label="Current password" value={currentPassword} onChange={setCurrentPassword} />
      <PasswordField id="new-password" label="New password" value={newPassword} onChange={setNewPassword} showStrength />
      {error && <p className="error">{error}</p>}
      {message && <p className="success">{message}</p>}
      <button className="btn">Update password</button>
    </form>
  )
}
