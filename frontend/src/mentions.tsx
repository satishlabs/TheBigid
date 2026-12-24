import { Link } from 'react-router-dom'

export function MentionText({ text }: { text?: string }) {
  if (!text) return null
  const parts = text.split(/(@[A-Za-z0-9_]{3,32})/g)
  return (
    <>
      {parts.map((part, index) => part.startsWith('@')
        ? <Link key={`${part}-${index}`} to={`/users/${part.slice(1)}`}>{part}</Link>
        : <span key={`${part}-${index}`}>{part}</span>)}
    </>
  )
}
