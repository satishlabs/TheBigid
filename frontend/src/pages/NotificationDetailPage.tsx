import { Navigate, useParams } from 'react-router-dom'

export function NotificationDetailPage() {
  const { id = '' } = useParams()
  return <Navigate to={`/posts/${id}`} replace />
}
