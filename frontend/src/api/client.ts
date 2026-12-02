import type {
  ApiErrorBody,
  AuthUser,
  Dashboard,
  Task,
  TaskPayload,
  TaskStatus,
  UpdateTaskPayload
} from '../types'

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly details?: unknown

  constructor(status: number, body: ApiErrorBody) {
    super(body.message || '请求失败')
    this.name = 'ApiError'
    this.status = status
    this.code = body.code || 'REQUEST_FAILED'
    this.details = body.details
  }
}

let csrfToken: string | null = null
let csrfHeader = 'X-XSRF-TOKEN'

async function ensureCsrf(): Promise<void> {
  if (csrfToken) {
    return
  }
  const response = await fetch('/api/auth/csrf', {
    credentials: 'same-origin',
    headers: { Accept: 'application/json' }
  })
  if (!response.ok) {
    throw new Error('无法初始化安全会话')
  }
  const payload = await response.json() as { token: string; headerName: string }
  csrfToken = payload.token
  csrfHeader = payload.headerName || csrfHeader
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method || 'GET').toUpperCase()
  if (method !== 'GET' && method !== 'HEAD') {
    await ensureCsrf()
  }
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body) {
    headers.set('Content-Type', 'application/json')
  }
  if (csrfToken && method !== 'GET' && method !== 'HEAD') {
    headers.set(csrfHeader, csrfToken)
  }

  const response = await fetch(path, {
    ...init,
    method,
    headers,
    credentials: 'same-origin'
  })
  if (response.status === 401) {
    window.dispatchEvent(new CustomEvent('moment:unauthorized'))
  }
  if (!response.ok) {
    let body: ApiErrorBody = { code: 'REQUEST_FAILED', message: '请求失败，请稍后重试' }
    try {
      body = await response.json()
    } catch {
      // Keep the fallback message for non-JSON failures.
    }
    throw new ApiError(response.status, body)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return response.json() as Promise<T>
}

export const api = {
  async login(email: string, password: string): Promise<AuthUser> {
    return request<AuthUser>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    })
  },
  me(): Promise<AuthUser> {
    return request<AuthUser>('/api/auth/me')
  },
  logout(): Promise<void> {
    return request('/api/auth/logout', { method: 'POST' })
  },
  dashboard(): Promise<Dashboard> {
    return request<Dashboard>('/api/dashboard')
  },
  tasks(status?: TaskStatus): Promise<Task[]> {
    const query = status ? `?status=${status}` : ''
    return request<Task[]>(`/api/tasks${query}`)
  },
  task(id: string): Promise<Task> {
    return request<Task>(`/api/tasks/${id}`)
  },
  createTask(payload: TaskPayload): Promise<Task> {
    return request<Task>('/api/tasks', {
      method: 'POST',
      body: JSON.stringify(payload)
    })
  },
  updateTask(id: string, payload: UpdateTaskPayload): Promise<Task> {
    return request<Task>(`/api/tasks/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    })
  },
  completeTask(id: string, version: number): Promise<Task> {
    return request<Task>(`/api/tasks/${id}/complete`, {
      method: 'POST',
      headers: { 'If-Match': String(version) }
    })
  },
  archiveTask(id: string, version: number): Promise<Task> {
    return request<Task>(`/api/tasks/${id}/archive`, {
      method: 'POST',
      headers: { 'If-Match': String(version) }
    })
  },
  restoreTask(id: string, version: number): Promise<Task> {
    return request<Task>(`/api/tasks/${id}/restore`, {
      method: 'POST',
      headers: { 'If-Match': String(version) }
    })
  },
  async drawRoaming(): Promise<Task | null> {
    return await request<Task | undefined>('/api/roaming/draw', { method: 'POST' }) ?? null
  },
  subscribePush(subscription: PushSubscriptionJSON): Promise<void> {
    return request('/api/push/subscriptions', {
      method: 'POST',
      body: JSON.stringify({
        endpoint: subscription.endpoint,
        keys: subscription.keys
      })
    })
  }
}
