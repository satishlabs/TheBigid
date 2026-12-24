import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { LoginForm } from '@/components/LoginForm'
import { RegisterForm } from '@/components/RegisterForm'
import { Modal } from '@/components/Modal'

type AuthMode = 'login' | 'register' | null

type AuthDialogApi = {
  openLogin: () => void
  openRegister: () => void
  closeAuth: () => void
}

const AuthDialogContext = createContext<AuthDialogApi>({
  openLogin: () => undefined,
  openRegister: () => undefined,
  closeAuth: () => undefined,
})

export function AuthDialogProvider({ children }: { children: ReactNode }) {
  const [mode, setMode] = useState<AuthMode>(null)
  const openLogin = useCallback(() => setMode('login'), [])
  const openRegister = useCallback(() => setMode('register'), [])
  const closeAuth = useCallback(() => setMode(null), [])
  const value = useMemo(() => ({ openLogin, openRegister, closeAuth }), [openLogin, openRegister, closeAuth])

  return (
    <AuthDialogContext.Provider value={value}>
      {children}
      {mode === 'login' && (
        <Modal title="Log in" onClose={closeAuth} wide>
          <LoginForm onSuccess={closeAuth} onSwitch={openRegister} />
        </Modal>
      )}
      {mode === 'register' && (
        <Modal title="Create account" onClose={closeAuth} wide>
          <RegisterForm onSuccess={closeAuth} onSwitch={openLogin} />
        </Modal>
      )}
    </AuthDialogContext.Provider>
  )
}

export function useAuthDialog() {
  return useContext(AuthDialogContext)
}
