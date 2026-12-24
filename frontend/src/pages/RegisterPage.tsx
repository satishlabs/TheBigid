import { useEffect } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from '@/context/auth'
import { useAuthDialog } from '@/context/auth-dialog'

export function RegisterPage() {
  const { user, loading } = useAuth()
  const { openRegister, closeAuth } = useAuthDialog()
  useEffect(() => {
    if (loading) return
    if (user) closeAuth()
    else openRegister()
  }, [user, loading, openRegister, closeAuth])
  if (loading) return <p className="card loading">Loading your session...</p>
  return <Navigate to="/" replace />
}
