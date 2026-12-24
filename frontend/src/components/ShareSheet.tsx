import { useToast } from '@/context/toast'
import { Modal } from './Modal'
import type { Post } from '@/types'

function postUrl(post: Post) {
  return `${window.location.origin}/posts/${post.id}`
}

function shareText(post: Post) {
  return `${post.title || 'BIGID conversation'} · ${postUrl(post)}`
}

export function ShareSheet({ post, onClose }: { post: Post; onClose: () => void }) {
  const toast = useToast()
  const url = postUrl(post)
  const text = shareText(post)
  const encodedUrl = encodeURIComponent(url)
  const encodedText = encodeURIComponent(text)

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(url)
      toast('Post link copied')
    } catch {
      toast(url, 'warn')
    }
  }

  const nativeShare = async () => {
    if (!navigator.share) {
      await copy()
      return
    }
    try {
      await navigator.share({ title: post.title || 'BIGID', text: post.body || text, url })
    } catch {
      // The member cancelled the native share sheet.
    }
  }

  const links = [
    { id: 'whatsapp', label: 'WhatsApp', href: `https://wa.me/?text=${encodedText}`, tone: 'whatsapp' },
    { id: 'facebook', label: 'Facebook', href: `https://www.facebook.com/sharer/sharer.php?u=${encodedUrl}`, tone: 'facebook' },
    { id: 'x', label: 'X', href: `https://twitter.com/intent/tweet?url=${encodedUrl}&text=${encodeURIComponent(post.title || 'BIGID')}`, tone: 'x' },
    { id: 'linkedin', label: 'LinkedIn', href: `https://www.linkedin.com/sharing/share-offsite/?url=${encodedUrl}`, tone: 'linkedin' },
    { id: 'telegram', label: 'Telegram', href: `https://t.me/share/url?url=${encodedUrl}&text=${encodeURIComponent(post.title || 'BIGID')}`, tone: 'telegram' },
    { id: 'email', label: 'Email', href: `mailto:?subject=${encodeURIComponent(post.title || 'BIGID')}&body=${encodedText}`, tone: 'email' },
  ]

  return (
    <Modal title="Share this ID" onClose={onClose}>
      <div className="share-sheet">
        <p className="muted">{post.title || 'Conversation'}</p>
        <div className="share-grid">
          {links.map((item) => (
            <a key={item.id} className={`share-btn ${item.tone}`} href={item.href} target="_blank" rel="noreferrer">
              {item.label}
            </a>
          ))}
        </div>
        <div className="actions">
          <button className="btn" onClick={() => void copy()}>Copy link</button>
          {typeof navigator !== 'undefined' && 'share' in navigator && (
            <button className="btn secondary" onClick={() => void nativeShare()}>More options</button>
          )}
        </div>
      </div>
    </Modal>
  )
}
