import { useState, type DragEvent } from 'react'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { useToast } from '@/context/toast'

export function ChangeAvatarPage() {
  const { user, refresh } = useAuth()
  const toast = useToast()
  const [preview, setPreview] = useState(user?.avatarPath)
  const [message, setMessage] = useState('')
  const [dragging, setDragging] = useState(false)

  const upload = async (file?: File) => {
    if (!file) return
    const data = new FormData()
    data.append('file', file)
    const stored = await api<{ path: string }>('/api/v1/uploads', { method: 'POST', body: data })
    await api('/api/v1/users/me/avatar', { method: 'PUT', body: JSON.stringify({ avatarPath: stored.path }) })
    setPreview(stored.path)
    await refresh()
    setMessage('Avatar updated')
    toast('Avatar updated')
  }

  const onDrop = (event: DragEvent<HTMLLabelElement>) => {
    event.preventDefault()
    setDragging(false)
    void upload(event.dataTransfer.files?.[0])
  }

  return (
    <div className="card auth-box stack" style={{ maxWidth: 480, margin: '12px auto' }}>
      <div>
        <h2>Change avatar</h2>
        <p className="muted">Drop a square image so it crops cleanly in the feed.</p>
      </div>
      <img className="avatar lg" src={mediaUrl(preview)} alt="" />
      <label
        className={`dropzone ${dragging ? 'active' : ''}`}
        htmlFor="avatar-file"
        onDragOver={(event) => { event.preventDefault(); setDragging(true) }}
        onDragLeave={() => setDragging(false)}
        onDrop={onDrop}
      >
        <strong>{dragging ? 'Drop to upload' : 'Drag an image here or click to browse'}</strong>
        <input id="avatar-file" type="file" accept="image/*" onChange={(e) => void upload(e.target.files?.[0])} />
      </label>
      {message && <p className="success">{message}</p>}
    </div>
  )
}
