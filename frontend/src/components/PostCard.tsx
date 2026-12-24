import { useEffect, useState, type KeyboardEvent, type MouseEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuthDialog } from '@/context/auth-dialog'
import { api, mediaUrl } from '@/lib/api'
import { useAuth } from '@/context/auth'
import { CATEGORY_META, TYPE_META, categoryLabel, firstUrl } from '@/lib/meta'
import { useToast } from '@/context/toast'
import { MentionText } from '@/lib/mentions'
import { usePeople } from '@/context/people'
import { CreatePostForm } from './CreatePostForm'
import { Modal } from './Modal'
import { ShareSheet } from './ShareSheet'
import type { Comment, Post } from '@/types'

function formatDate(value?: string) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '' : date.toLocaleString(undefined, { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit' })
}

function fallbackImage(type: Post['type']) {
  if (type === 'EVENT') return '/images/defaultevent.png'
  if (type === 'VISUAL') return '/images/defaultvisual.png'
  if (type === 'QUESTION') return '/images/defaultquestion.png'
  if (type === 'LINK') return '/images/defaultlink.png'
  return '/images/defaultgeneral.png'
}

function readingMinutes(text?: string) {
  const words = (text || '').trim().split(/\s+/).filter(Boolean).length
  return Math.max(1, Math.round(words / 200) || 1)
}

export function PostCard({
  post,
  onChange,
  highlighted,
  onFocus,
  startOpen,
  onDeleted,
}: {
  post: Post
  onChange: (post: Post) => void
  highlighted?: boolean
  onFocus?: () => void
  startOpen?: boolean
  onDeleted?: (id: number) => void
}) {
  const { user } = useAuth()
  const { openLogin } = useAuthDialog()
  const { openPerson } = usePeople()
  const toast = useToast()
  const navigate = useNavigate()
  const [open, setOpen] = useState(Boolean(startOpen) || post.type === 'QUESTION')
  const [comments, setComments] = useState<Comment[]>([])
  const [loadedComments, setLoadedComments] = useState(false)
  const [commentText, setCommentText] = useState('')
  const [replyText, setReplyText] = useState<Record<number, string>>({})
  const [error, setError] = useState('')
  const [reporting, setReporting] = useState(false)
  const [reason, setReason] = useState('')
  const [copied, setCopied] = useState(false)
  const [editing, setEditing] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [sharing, setSharing] = useState(false)
  const [summary, setSummary] = useState('')
  const [summarizing, setSummarizing] = useState(false)
  const mine = Boolean(user && !post.anonymous && user.username === post.username)
  const link = firstUrl(post.body) || firstUrl(post.title)

  const openDetails = (event: MouseEvent<HTMLElement>) => {
    const target = event.target as HTMLElement
    if (target.closest('button, a, input, textarea, select, label')) {
      onFocus?.()
      return
    }
    onFocus?.()
    if (!startOpen) navigate(`/posts/${post.id}`)
  }

  const refreshComments = async () => {
    setComments(await api<Comment[]>(`/api/v1/posts/${post.id}/comments`))
    setLoadedComments(true)
  }

  useEffect(() => {
    if (open && !loadedComments) void refreshComments()
  }, [open, loadedComments, post.id])

  const toggle = async () => {
    const next = !open
    setOpen(next)
    if (next && !loadedComments) await refreshComments()
  }

  const act = async (fn: () => Promise<Post>, ok?: string) => {
    if (!user) {
      setError('Please log in to continue')
      toast('Please log in to continue', 'warn')
      return
    }
    try {
      onChange(await fn())
      setError('')
      if (ok) toast(ok)
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Action failed'
      setError(message)
      toast(message, 'warn')
    }
  }

  const submitOnEnter = (event: KeyboardEvent<HTMLInputElement>, run: () => void) => {
    if (event.key === 'Enter') {
      event.preventDefault()
      run()
    }
  }

  const addComment = () => {
    if (!user) {
      setError('Please log in to continue')
      return
    }
    if (!commentText.trim()) return
    void api(`/api/v1/posts/${post.id}/comments`, { method: 'POST', body: JSON.stringify({ content: commentText }) }).then(() => {
      setCommentText('')
      onChange({ ...post, commentsCount: post.commentsCount + 1 })
      toast(post.type === 'QUESTION' ? 'Answer posted' : 'Comment posted')
      return refreshComments()
    }).catch((err: unknown) => setError(err instanceof Error ? err.message : 'Could not comment'))
  }

  const copyLink = async () => {
    if (!link) return
    try {
      await navigator.clipboard.writeText(link)
      setCopied(true)
      toast('Link copied')
      window.setTimeout(() => setCopied(false), 1600)
    } catch {
      toast('Could not copy link', 'warn')
    }
  }

  const copyPage = async () => {
    try {
      await navigator.clipboard.writeText(`${window.location.origin}/posts/${post.id}`)
      toast('Post link copied')
    } catch {
      toast('Could not copy this post link', 'warn')
    }
  }

  const summarize = async () => {
    if (!user) {
      openLogin()
      return
    }
    setSummarizing(true)
    try {
      const result = await api<{ summary?: string }>('/api/v1/ai/assist', {
        method: 'POST',
        body: JSON.stringify({ action: 'SUMMARY', postId: post.id }),
      })
      setSummary(result.summary || 'No summary available yet.')
    } catch (err) {
      toast(err instanceof Error ? err.message : 'Could not summarize', 'warn')
    } finally {
      setSummarizing(false)
    }
  }

  return (
    <article
      id={`post-${post.id}`}
      className={`card post post-${post.type.toLowerCase()} ${highlighted ? 'highlighted' : ''} ${startOpen ? '' : 'post-openable'}`}
      onClick={openDetails}
    >
      <div className="vote-rail">
        <button
          className={`rail-btn ${post.voteState?.upVote ? 'active' : ''}`}
          aria-label="Upvote"
          onClick={(event) => {
            event.stopPropagation()
            void act(() => api(`/api/v1/posts/${post.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'UP' }) }), post.voteState?.upVote ? 'Upvote removed' : 'Upvoted')
          }}
        >
          ▲
        </button>
        <strong>{post.voteCount}</strong>
        <button
          className={`rail-btn ${post.voteState?.downVote ? 'active down' : ''}`}
          aria-label="Downvote"
          onClick={(event) => {
            event.stopPropagation()
            void act(() => api(`/api/v1/posts/${post.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'DOWN' }) }), post.voteState?.downVote ? 'Downvote removed' : 'Downvoted')
          }}
        >
          ▼
        </button>
      </div>
      <div className="post-main">
        <header className="post-head">
          <div className="post-author">
            <img className="avatar" src={mediaUrl(post.avatarPath)} alt="" />
            <div>
              {post.anonymous ? <strong>Anonymous</strong> : (
                <button type="button" className="author-link" onClick={(event) => { event.stopPropagation(); openPerson(post.username) }}>
                  {post.username}
                </button>
              )}
              <div className="muted">
                {post.location || 'Unknown location'}
                {formatDate(post.createdAt) ? ` · ${formatDate(post.createdAt)}` : ''}
              </div>
            </div>
          </div>
          <div className="chips">
            <span className={`chip type-chip type-${post.type.toLowerCase()}`}>{TYPE_META[post.type].label}</span>
            <span className={`chip tone-${CATEGORY_META[post.category].tone}`}>{categoryLabel(post.category, post.userInputCategory)}</span>
            {post.nsfw && <span className="chip quiet">NSFW</span>}
            {post.privatePost && <span className="chip quiet">Private</span>}
          </div>
        </header>

        {post.type === 'VISUAL' && (
          <img className="post-image visual-hero" src={post.imagePath ? mediaUrl(post.imagePath) : fallbackImage(post.type)} alt="" />
        )}
        {post.type === 'EVENT' && (
          <div className="event-banner">
            <div>
              <span className="eyebrow">Happening</span>
              <strong>{post.eventDate ? formatDate(post.eventDate) : 'Date to be announced'}</strong>
            </div>
            <span>{post.location || post.country || 'Place TBA'} · {post.rsvpCount ?? 0} going</span>
          </div>
        )}
        {post.type === 'QUESTION' && <div className="question-mark">?</div>}
        {post.type === 'LINK' && link && (
          <a className="link-preview" href={link} target="_blank" rel="noreferrer" onClick={(event) => event.stopPropagation()}>
            <span className="eyebrow">Open link</span>
            <strong>{link.replace(/^https?:\/\//, '')}</strong>
          </a>
        )}

        <h2 className="post-title">
          <Link to={`/posts/${post.id}`} onClick={(event) => event.stopPropagation()}>
            {post.title || TYPE_META[post.type].label}
          </Link>
        </h2>
        {post.type !== 'VISUAL' && post.imagePath && <img className="post-image" src={mediaUrl(post.imagePath)} alt="" />}
        {post.type === 'GENERAL' ? <blockquote className="idea-quote"><MentionText text={post.body} /></blockquote> : <p className="post-body"><MentionText text={post.body} /></p>}
        {post.hidden && <p className="muted">This ID is hidden from the public feed.</p>}
        {post.privatePost && <p className="muted">This ID is private. Only you can open it.</p>}
        {(post.toField || post.fromField) && (
          <p className="addressed">To {post.toField || 'anyone'} · From {post.fromField || post.username}</p>
        )}
        <div className="stat-row">
          <span>{post.commentsCount} {post.type === 'QUESTION' ? 'answers' : 'comments'}</span>
          <span>{post.savedCount} saves</span>
          <span>{post.pushCount} pushes</span>
          <span>{readingMinutes(post.body)} min read</span>
        </div>
        <div className="actions" onClick={(event) => event.stopPropagation()}>
          <div className="actions-main">
            {!startOpen && (
              <button className="ghost-btn" onClick={() => navigate(`/posts/${post.id}`)}>View details</button>
            )}
            <button className="ghost-btn" onClick={() => void toggle()}>
              {open ? 'Hide thread' : post.type === 'QUESTION' ? 'See answers' : 'Open discussion'}
            </button>
            <button
              className={`ghost-btn push-btn ${post.voteState?.pushed ? 'active' : ''}`}
              onClick={() => void act(() => api(`/api/v1/posts/${post.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'PUSH' }) }), post.voteState?.pushed ? 'Push removed' : 'Pushed this ID')}
            >
              {post.voteState?.pushed ? 'Pushed' : 'Push'}
            </button>
            <button
              className={`ghost-btn ${post.saved ? 'active' : ''}`}
              onClick={() => void act(() => api(`/api/v1/posts/${post.id}/save`, { method: post.saved ? 'DELETE' : 'POST' }), post.saved ? 'Removed from saved' : 'Saved')}
            >
              {post.saved ? 'Saved' : 'Save'}
            </button>
            <button
              className={`ghost-btn ${post.following ? 'active' : ''}`}
              onClick={() => void act(() => api(`/api/v1/posts/${post.id}/follow`, { method: 'POST' }), post.following ? 'Unfollowed thread' : 'Following thread')}
            >
              {post.following ? 'Following' : 'Follow'}
            </button>
            {post.following && (
              <button
                className="ghost-btn"
                onClick={() => void act(() => api(`/api/v1/posts/${post.id}/notifications`, { method: 'PUT', body: JSON.stringify({ enabled: !post.notificationsEnabled }) }), post.notificationsEnabled ? 'Thread muted' : 'Thread alerts on')}
              >
                {post.notificationsEnabled ? 'Mute' : 'Notify'}
              </button>
            )}
            {post.type === 'LINK' && link && (
              <button className="ghost-btn" onClick={() => void copyLink()}>{copied ? 'Copied' : 'Copy link'}</button>
            )}
            <button className="ghost-btn" onClick={() => void copyPage()}>Copy page</button>
            <button className="ghost-btn" onClick={() => setSharing(true)}>Share</button>
            <button className="ghost-btn" onClick={() => void summarize()}>{summarizing ? 'Summarizing...' : 'AI summary'}</button>
            {post.type === 'EVENT' && (
              <>
                <button
                  className={`ghost-btn ${post.rsvped ? 'active' : ''}`}
                  onClick={() => void act(() => api(`/api/v1/posts/${post.id}/rsvp`, { method: post.rsvped ? 'DELETE' : 'POST', body: post.rsvped ? undefined : JSON.stringify({ reminder: true }) }), post.rsvped ? 'RSVP cancelled' : 'You are going')}
                >
                  {post.rsvped ? 'Going' : 'RSVP'}
                </button>
                <a className="ghost-btn" href={`/api/v1/posts/${post.id}/calendar.ics`}>Add to calendar</a>
              </>
            )}
          </div>
          <div className="actions-meta">
            {mine && <button className="ghost-btn" onClick={() => setEditing(true)}>Edit</button>}
            {mine && (
              <button className="ghost-btn" onClick={() => setDeleting(true)}>Delete</button>
            )}
            <button className="ghost-btn" onClick={() => setReporting(true)}>Report</button>
            {!post.anonymous && !mine && (
              <button type="button" className="ghost-btn" onClick={() => openPerson(post.username)}>Connect</button>
            )}
          </div>
        </div>
        {summary && (
          <div className="ai-summary">
            <strong>AI summary</strong>
            <p>{summary}</p>
          </div>
        )}
        {sharing && <ShareSheet post={post} onClose={() => setSharing(false)} />}
        {editing && (
          <Modal title="Edit ID" onClose={() => setEditing(false)} wide>
            <CreatePostForm
              editing={post}
              onCancel={() => setEditing(false)}
              onCreated={(updated) => { onChange(updated); setEditing(false) }}
            />
          </Modal>
        )}

        {reporting && (
          <Modal title="Report this ID" onClose={() => setReporting(false)}>
            <div className="report-box" onClick={(event) => event.stopPropagation()}>
              <textarea rows={3} value={reason} onChange={(e) => setReason(e.target.value)} placeholder="What should moderators know?" />
              <div className="actions">
                <button className="btn danger" onClick={() => {
                  void act(() => api(`/api/v1/posts/${post.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'NSFW', reason }) }), 'Report sent')
                  setReporting(false)
                  setReason('')
                }}>Send report</button>
                <button className="btn secondary" onClick={() => setReporting(false)}>Cancel</button>
              </div>
            </div>
          </Modal>
        )}

        {deleting && (
          <Modal title="Delete this ID?" onClose={() => setDeleting(false)}>
            <p>This removes the post from the feed. You cannot undo this.</p>
            <div className="actions">
              <button className="btn danger" onClick={() => {
                void api(`/api/v1/posts/${post.id}`, { method: 'DELETE' }).then(() => {
                  toast('Post deleted')
                  setDeleting(false)
                  onDeleted?.(post.id)
                }).catch((err: unknown) => toast(err instanceof Error ? err.message : 'Could not delete', 'warn'))
              }}>Delete</button>
              <button className="btn secondary" onClick={() => setDeleting(false)}>Cancel</button>
            </div>
          </Modal>
        )}

        {open && (
          <div className="thread" onClick={(event) => event.stopPropagation()}>
            {comments.map((comment) => (
              <div className={`comment ${post.type === 'QUESTION' ? 'answer' : ''} ${comment.accepted ? 'accepted' : ''}`} key={comment.id}>
                <strong>{comment.username}</strong>
                {comment.accepted && <span className="chip quiet">Accepted answer</span>}
                {comment.pinned && <span className="chip quiet">Pinned</span>}
                <p><MentionText text={comment.content} /></p>
                <div className="actions">
                  {user?.username === comment.username && (
                    <button className="ghost-btn" onClick={() => {
                      const next = window.prompt('Edit comment', comment.content)
                      if (!next?.trim()) return
                      void api(`/api/v1/comments/${comment.id}`, { method: 'PUT', body: JSON.stringify({ content: next.trim() }) }).then(() => refreshComments())
                    }}>Edit</button>
                  )}
                  {mine && (
                    <button className="ghost-btn" onClick={() => void api(`/api/v1/posts/${post.id}/pin/${comment.id}`, { method: 'POST' }).then(() => { toast('Comment pinned'); return refreshComments() })}>Pin</button>
                  )}
                  {mine && post.type === 'QUESTION' && !comment.accepted && (
                    <button className="ghost-btn" onClick={() => void api(`/api/v1/comments/${comment.id}/accept`, { method: 'POST' }).then(() => {
                      toast('Answer accepted')
                      onChange({ ...post, acceptedCommentId: comment.id })
                      return refreshComments()
                    })}>Accept answer</button>
                  )}
                  <button className="ghost-btn" onClick={() => {
                    if (!user) {
                      toast('Please log in to continue', 'warn')
                      return
                    }
                    void api(`/api/v1/comments/${comment.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'UP' }) }).then(() => refreshComments())
                  }}>Like {comment.likeCount}</button>
                  <button className="ghost-btn" onClick={() => {
                    if (!user) {
                      toast('Please log in to continue', 'warn')
                      return
                    }
                    void api(`/api/v1/comments/${comment.id}/votes`, { method: 'POST', body: JSON.stringify({ type: 'DOWN' }) }).then(() => refreshComments())
                  }}>Dislike</button>
                </div>
                {comment.replies.map((reply) => (
                  <div className="reply" key={reply.id}>
                    <strong>{reply.username}</strong> <MentionText text={reply.content} />
                    <button className="ghost-btn" onClick={() => {
                      if (!user) {
                        toast('Please log in to continue', 'warn')
                        return
                      }
                      void api(`/api/v1/replies/${reply.id}/votes`, { method: 'POST' }).then(() => refreshComments())
                    }}>Like {reply.likeCount}</button>
                  </div>
                ))}
                {user ? (
                  <div className="comment-box" style={{ marginTop: 8 }}>
                    <input
                      value={replyText[comment.id] || ''}
                      onChange={(e) => setReplyText({ ...replyText, [comment.id]: e.target.value })}
                      placeholder="Write a reply"
                      onKeyDown={(event) => submitOnEnter(event, () => {
                        if (!(replyText[comment.id] || '').trim()) return
                        void api(`/api/v1/comments/${comment.id}/replies`, { method: 'POST', body: JSON.stringify({ content: replyText[comment.id] }) }).then(() => {
                          setReplyText({ ...replyText, [comment.id]: '' })
                          toast('Reply posted')
                          return refreshComments()
                        })
                      })}
                    />
                    <button className="btn" onClick={() => {
                      void api(`/api/v1/comments/${comment.id}/replies`, { method: 'POST', body: JSON.stringify({ content: replyText[comment.id] }) }).then(() => {
                        setReplyText({ ...replyText, [comment.id]: '' })
                        toast('Reply posted')
                        return refreshComments()
                      })
                    }}>Reply</button>
                  </div>
                ) : (
                  <p className="join-thread muted">
                    <button type="button" className="linkish" onClick={openLogin}>Log in</button> to reply.
                  </p>
                )}
              </div>
            ))}
            {user ? (
              <div className="comment-box">
                <input
                  value={commentText}
                  onChange={(e) => setCommentText(e.target.value)}
                  placeholder={post.type === 'QUESTION' ? 'Write an answer. Use @name to mention someone' : 'Add a comment. Use @name to mention someone'}
                  onKeyDown={(event) => submitOnEnter(event, addComment)}
                />
                <button className="btn" onClick={addComment}>{post.type === 'QUESTION' ? 'Answer' : 'Comment'}</button>
              </div>
            ) : (
              <p className="join-thread muted">
                <button type="button" className="linkish" onClick={openLogin}>Log in</button> to {post.type === 'QUESTION' ? 'answer' : 'comment'}.
              </p>
            )}
          </div>
        )}
        {error && <p className="error">{error}</p>}
      </div>
    </article>
  )
}
