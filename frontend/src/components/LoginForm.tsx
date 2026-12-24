import { useState, type FormEvent } from 'react'
import { useAuth } from '@/context/auth'
import { PasswordField } from './PasswordField'
import { api } from '@/lib/api'
import { useToast } from '@/context/toast'

export function LoginForm({ onSuccess, onSwitch }: { onSuccess: () => void; onSwitch: () => void }) {
  const { login } = useAuth()
  const toast = useToast()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [resetUser, setResetUser] = useState('')
  const [resetToken, setResetToken] = useState('')
  const [resetPassword, setResetPassword] = useState('')
  const [resetMode, setResetMode] = useState(false)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    try {
      await login(username, password)
      toast(`Welcome back, ${username}`)
      onSuccess()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-modal">
      <section className="auth-modal-brand">
        <p className="eyebrow light">Members</p>
        <h3>Welcome back</h3>
        <p>Sign in to publish ideas, follow conversations, and keep up with activity around the places you care about.</p>
      </section>
      <form className="stack" onSubmit={(e) => void submit(e)}>
        <p className="muted">Use your BIGID username and password.</p>
        <div className="field">
          <label htmlFor="login-username">Username</label>
          <input id="login-username" autoComplete="username" value={username} onChange={(e) => setUsername(e.target.value)} />
        </div>
        <PasswordField id="login-password" label="Password" autoComplete="current-password" value={password} onChange={setPassword} />
        {error && <p className="error">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Signing in...' : 'Log in'}</button>
        <button type="button" className="linkish" onClick={onSwitch}>Need an account? Create one</button>
        <button type="button" className="linkish" onClick={() => setResetMode((value) => !value)}>{resetMode ? 'Back to log in' : 'Forgot password?'}</button>
        {resetMode && (
          <div className="stack">
            <input placeholder="Username or email" value={resetUser} onChange={(e) => setResetUser(e.target.value)} />
            <button type="button" className="btn secondary" onClick={() => void api('/api/v1/auth/forgot-password', { method: 'POST', body: JSON.stringify({ usernameOrEmail: resetUser }) }).then(() => toast('Reset token is in the local mailbox')).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not start reset', 'warn'))}>Send reset token</button>
            <input placeholder="Reset token" value={resetToken} onChange={(e) => setResetToken(e.target.value)} />
            <input placeholder="New password" type="password" value={resetPassword} onChange={(e) => setResetPassword(e.target.value)} />
            <button type="button" className="btn" onClick={() => void api('/api/v1/auth/reset-password', { method: 'POST', body: JSON.stringify({ token: resetToken, newPassword: resetPassword }) }).then(() => toast('Password reset. You can log in now.')).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not reset password', 'warn'))}>Reset password</button>
          </div>
        )}
      </form>
    </div>
  )
}
