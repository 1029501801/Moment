export type TaskType = 'NORMAL' | 'ROAMING'
export type TaskStatus = 'PENDING' | 'COMPLETED' | 'ARCHIVED'
export type DashboardMode = 'LOCKED' | 'NORMAL' | 'EMPTY'

export interface AuthUser {
  email: string
  timezone: string
}

export interface Task {
  id: string
  title: string
  type: TaskType
  deadlineAt?: string
  scheduledStartAt?: string
  scheduledEndAt?: string
  estimatedDurationMin?: number
  status: TaskStatus
  createdAt: string
  updatedAt: string
  completedAt?: string
  overdue: boolean
  version: number
}

export interface TaskPayload {
  title: string
  type: TaskType
  deadlineAt?: string | null
  scheduledStartAt?: string | null
  scheduledEndAt?: string | null
  estimatedDurationMin?: number | null
}

export interface UpdateTaskPayload extends TaskPayload {
  version: number
}

export interface ActiveBlock {
  taskId: string
  startsAt: string
  endsAt: string
}

export interface Dashboard {
  serverTime: string
  mode: DashboardMode
  currentTask?: Task
  activeBlock?: ActiveBlock
  roamingCandidateCount: number
  revision: number
}

export interface ApiErrorBody {
  code: string
  message: string
  details?: unknown
  fieldErrors?: Array<{ field: string; message: string }>
}
