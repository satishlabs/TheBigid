const TOKEN_KEY = 'bigid.token'

function storage(): Storage | null {
  try {
    return globalThis.localStorage ?? null
  } catch {
    return null
  }
}

export function getToken(): string | null {
  return storage()?.getItem(TOKEN_KEY) ?? null
}

export function setToken(token: string | null) {
  const store = storage()
  if (!store) return
  if (token) store.setItem(TOKEN_KEY, token)
  else store.removeItem(TOKEN_KEY)
}

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)
  if (!(options.body instanceof FormData) && !headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json')
  }
  const token = getToken()
  if (token) headers.set('Authorization', `Bearer ${token}`)
  const response = await fetch(path, { ...options, headers })
  if (response.status === 204) return undefined as T
  const text = await response.text()
  const data = text ? JSON.parse(text) : null
  if (!response.ok) {
    const fieldErrors = Array.isArray(data?.errors)
      ? data.errors.map((item: { field?: string; message?: string }) => [item.field, item.message].filter(Boolean).join(' ')).join('. ')
      : ''
    throw new ApiError(response.status, fieldErrors || data?.detail || data?.message || 'Request failed')
  }
  return data as T
}

export function mediaUrl(path?: string | null): string {
  if (!path) return '/images/default.png'
  if (path.startsWith('http') || path.startsWith('/')) return path
  return `/api/v1/media/${path}`
}
