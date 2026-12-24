import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { UserActionsModal } from './components/UserActionsModal'

type PeopleApi = {
  openPerson: (username: string) => void
}

const PeopleContext = createContext<PeopleApi>({ openPerson: () => undefined })

export function PeopleProvider({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState<string | null>(null)
  const openPerson = useCallback((next: string) => setUsername(next), [])
  const value = useMemo(() => ({ openPerson }), [openPerson])

  return (
    <PeopleContext.Provider value={value}>
      {children}
      {username && <UserActionsModal username={username} onClose={() => setUsername(null)} />}
    </PeopleContext.Provider>
  )
}

export function usePeople() {
  return useContext(PeopleContext)
}
