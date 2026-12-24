import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { CreatePostForm } from '@/components/CreatePostForm'
import { Modal } from '@/components/Modal'
import type { Post } from '@/types'

type ComposeApi = {
  openComposer: (onCreated?: (post: Post) => void, initialPlace?: { location?: string; country?: string; latitude?: number; longitude?: number }) => void
}

const ComposeContext = createContext<ComposeApi>({ openComposer: () => undefined })

export function ComposeProvider({ children }: { children: ReactNode }) {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [onCreated, setOnCreated] = useState<((post: Post) => void) | undefined>()
  const [place, setPlace] = useState<{ location?: string; country?: string; latitude?: number; longitude?: number }>()

  const openComposer = useCallback((callback?: (post: Post) => void, initialPlace?: { location?: string; country?: string; latitude?: number; longitude?: number }) => {
    setOnCreated(() => callback)
    setPlace(initialPlace)
    setOpen(true)
  }, [])

  const close = useCallback(() => {
    setOpen(false)
    setOnCreated(undefined)
  }, [])

  const value = useMemo(() => ({ openComposer }), [openComposer])

  return (
    <ComposeContext.Provider value={value}>
      {children}
      {open && (
        <Modal title="Create ID" onClose={close} wide>
          <CreatePostForm
            initialPlace={place}
            onCancel={close}
            onCreated={(post) => {
              onCreated?.(post)
              close()
              navigate(`/posts/${post.id}`)
            }}
          />
        </Modal>
      )}
    </ComposeContext.Provider>
  )
}

export function useCompose() {
  return useContext(ComposeContext)
}
