import { useEffect, useState, type FormEvent } from 'react'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { timeAgo } from '@/lib/time'
import { useToast } from '@/context/toast'
import type { ConnectionRequest, Conversation, DirectMessage, User } from '@/types'
import { Modal } from './Modal'

export function MessagesPanel({ startWith, onClose }: { startWith?: string; onClose: () => void }) {
  const { user } = useAuth()
  const toast = useToast()
  const [tab, setTab] = useState<'inbox' | 'requests' | 'people'>('inbox')
  const [conversations, setConversations] = useState<Conversation[]>([])
  const [requests, setRequests] = useState<ConnectionRequest[]>([])
  const [people, setPeople] = useState<User[]>([])
  const [active, setActive] = useState<Conversation | null>(null)
  const [messages, setMessages] = useState<DirectMessage[]>([])
  const [draft, setDraft] = useState('')
  const [replyTo, setReplyTo] = useState<DirectMessage | null>(null)
  const [typing, setTyping] = useState('')
  const [attachment, setAttachment] = useState('')

  const loadLists = async () => {
    const [nextConversations, nextRequests, nextPeople] = await Promise.all([
      api<Conversation[]>('/api/v1/conversations'),
      api<ConnectionRequest[]>('/api/v1/users/me/connection-requests'),
      api<User[]>('/api/v1/users/me/connections'),
    ])
    setConversations(nextConversations)
    setRequests(nextRequests)
    setPeople(nextPeople)
    return nextConversations
  }

  const openConversation = async (username: string) => {
    const conversation = await api<Conversation>('/api/v1/conversations', {
      method: 'POST',
      body: JSON.stringify({ username }),
    })
    setActive(conversation)
    setMessages(await api<DirectMessage[]>(`/api/v1/conversations/${conversation.id}/messages`))
    await loadLists()
  }

  useEffect(() => {
    void loadLists().then((items) => {
      if (startWith) return openConversation(startWith)
      if (items[0] && !active) {
        setActive(items[0])
        return api<DirectMessage[]>(`/api/v1/conversations/${items[0].id}/messages`).then(setMessages)
      }
      return undefined
    }).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not load messages', 'warn'))
  }, [startWith])

  const send = async (event: FormEvent) => {
    event.preventDefault()
    if (!active || (!draft.trim() && !attachment)) return
    try {
      const message = await api<DirectMessage>(`/api/v1/conversations/${active.id}/messages`, {
        method: 'POST',
        body: JSON.stringify({ body: draft.trim(), attachmentPath: attachment || undefined, replyToId: replyTo?.id }),
      })
      setMessages((current) => [...current, message])
      setDraft('')
      setReplyTo(null)
      setAttachment('')
      await loadLists()
    } catch (err) {
      toast(err instanceof Error ? err.message : 'Could not send message', 'warn')
    }
  }

  const respond = (username: string, action: 'accept' | 'decline') => {
    void api(`/api/v1/users/${username}/connect/${action}`, { method: 'POST' }).then(() => {
      toast(action === 'accept' ? 'You are now connected' : 'Request declined')
      return loadLists()
    }).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not update request', 'warn'))
  }

  return (
    <Modal title="Messages" onClose={onClose} wide>
      <div className="messages-layout">
        <aside className="messages-side">
          <div className="chips">
            <button className={`chip ${tab === 'inbox' ? 'active' : ''}`} onClick={() => setTab('inbox')}>Inbox</button>
            <button className={`chip ${tab === 'requests' ? 'active' : ''}`} onClick={() => setTab('requests')}>Requests {requests.length}</button>
            <button className={`chip ${tab === 'people' ? 'active' : ''}`} onClick={() => setTab('people')}>Connections</button>
          </div>
          {tab === 'inbox' && conversations.length === 0 && <p className="muted">No conversations yet. Connect with a member, then send a message.</p>}
          {tab === 'inbox' && conversations.map((item) => (
            <button key={item.id} className={`conversation-row ${active?.id === item.id ? 'active' : ''}`} onClick={() => void openConversation(item.username)}>
              <img className="avatar" src={mediaUrl(item.avatarPath)} alt="" />
              <span>
                <strong>{item.username}</strong>
                <em>{item.lastMessage || 'No messages yet'}</em>
              </span>
              {item.unreadCount > 0 && <b>{item.unreadCount}</b>}
            </button>
          ))}
          {tab === 'requests' && requests.length === 0 && <p className="muted">No pending requests.</p>}
          {tab === 'requests' && requests.map((item) => (
            <div key={item.id} className="conversation-row">
              <img className="avatar" src={mediaUrl(item.avatarPath)} alt="" />
              <span>
                <strong>{item.username}</strong>
                <em>{[item.location, item.country].filter(Boolean).join(', ') || 'Wants to connect'}</em>
              </span>
              <div className="actions">
                <button className="btn" onClick={() => respond(item.username, 'accept')}>Accept</button>
                <button className="btn secondary" onClick={() => respond(item.username, 'decline')}>Decline</button>
              </div>
            </div>
          ))}
          {tab === 'people' && people.length === 0 && <p className="muted">No connections yet.</p>}
          {tab === 'people' && people.map((item) => (
            <button key={item.id} className="conversation-row" onClick={() => void openConversation(item.username)}>
              <img className="avatar" src={mediaUrl(item.avatarPath)} alt="" />
              <span>
                <strong>{item.username}</strong>
                <em>{[item.location, item.country].filter(Boolean).join(', ') || 'Connected'}</em>
              </span>
            </button>
          ))}
        </aside>
        <section className="messages-thread">
          {!active && <p className="muted">Choose a conversation or open a connection to start messaging.</p>}
          {active && (
            <>
              <div className="messages-thread-head">
                <strong>{active.username}</strong>
                <span className="muted">Private conversation</span>
              </div>
              <div className="messages-list">
                {messages.map((item) => (
                  <div key={item.id} className={`message-bubble ${item.senderUsername === user?.username ? 'mine' : ''}`}>
                    {item.replyToId && <small>Reply to #{item.replyToId}</small>}
                    <p>{item.body}</p>
                    {item.attachmentPath && <img src={item.attachmentPath.startsWith('/') ? item.attachmentPath : `/api/v1/media/${item.attachmentPath}`} alt="" />}
                    <small>{timeAgo(item.createdAt)}{item.senderUsername === user?.username ? (item.readAt ? ' · Read' : ' · Sent') : ''}</small>
                    <button type="button" className="linkish" onClick={() => setReplyTo(item)}>Reply</button>
                  </div>
                ))}
                {typing && <p className="muted">{typing} is typing...</p>}
              </div>
              {replyTo && <p className="muted">Replying to: {replyTo.body}</p>}
              <form className="comment-box" onSubmit={(event) => void send(event)}>
                <input
                  value={draft}
                  onChange={(event) => {
                    setDraft(event.target.value)
                    if (active) void api(`/api/v1/conversations/${active.id}/typing`, { method: 'POST', body: JSON.stringify({ typing: true }) })
                  }}
                  onBlur={() => {
                    if (!active) return
                    void api(`/api/v1/conversations/${active.id}/typing`, { method: 'POST', body: JSON.stringify({ typing: false }) })
                    void api<{ username: string }[]>(`/api/v1/conversations/${active.id}/typing`).then((items) => setTyping(items[0]?.username ?? '')).catch(() => setTyping(''))
                  }}
                  placeholder={`Message ${active.username}`}
                />
                <input value={attachment} onChange={(event) => setAttachment(event.target.value)} placeholder="Image path" />
                <button className="btn" type="submit">Send</button>
              </form>
            </>
          )}
        </section>
      </div>
    </Modal>
  )
}
