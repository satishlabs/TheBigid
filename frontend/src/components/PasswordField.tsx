import { useState } from 'react'

export function PasswordField({
  id,
  label,
  value,
  onChange,
  autoComplete,
  showStrength,
  required,
  error,
}: {
  id: string
  label: string
  value: string
  onChange: (value: string) => void
  autoComplete?: string
  showStrength?: boolean
  required?: boolean
  error?: string
}) {
  const [visible, setVisible] = useState(false)
  const score = [value.length >= 8, /[A-Z]/.test(value), /\d/.test(value), /[^A-Za-z0-9]/.test(value)].filter(Boolean).length
  const labels = ['Too short', 'Weak', 'Fair', 'Good', 'Strong']

  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <div className="password-row">
        <input
          id={id}
          type={visible ? 'text' : 'password'}
          autoComplete={autoComplete}
          value={value}
          required={required}
          onChange={(e) => onChange(e.target.value)}
        />
        <button type="button" className="ghost-btn" onClick={() => setVisible((current) => !current)}>
          {visible ? 'Hide' : 'Show'}
        </button>
      </div>
      {showStrength && value && (
        <div className="strength" aria-live="polite">
          <span className={`strength-bar s${score}`} />
          <small>{labels[score]}</small>
        </div>
      )}
      {error && <small className="error">{error}</small>}
    </div>
  )
}
