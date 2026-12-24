import type { ReactNode } from 'react'
import { useAuthDialog } from '@/context/auth-dialog'

export function AuthGate({ children, className }: { children: ReactNode; className?: string }) {
  const { openLogin } = useAuthDialog()
  return (
    <button type="button" className={className ?? 'linkish'} onClick={openLogin}>
      {children}
    </button>
  )
}
