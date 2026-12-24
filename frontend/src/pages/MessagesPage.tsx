import { useNavigate } from 'react-router-dom'
import { MessagesPanel } from '../components/MessagesPanel'

export function MessagesPage() {
  const navigate = useNavigate()
  return <MessagesPanel onClose={() => navigate('/')} />
}
