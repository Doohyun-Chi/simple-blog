import { ApiError } from './apiClient.ts'

/** Where a board (the ADR issues or the worklog list) stands: loading, showing its rows, not found, or signed out. */
export const BoardStatus = { LOADING: 'loading', READY: 'ready', NOT_FOUND: 'notFound', SIGNED_OUT: 'signedOut' } as const
export type BoardStatus = (typeof BoardStatus)[keyof typeof BoardStatus]

/** The fields every board keeps, whatever rows it holds. */
export interface BoardFields {
  status: BoardStatus
  /** When the board was last checked with the server; null before the first answer. */
  checkedAt: Date | null
  /** Whether the last refresh failed. The rows stay as they were. */
  failed: boolean
}

/** The state after a refresh failed: a lost session or a missing post ends the board; any other failure keeps what it shows. */
export function failedStateOf<T extends BoardFields>(state: T, error: unknown): T {
  if (error instanceof ApiError && error.status === 401) {
    return { ...state, status: BoardStatus.SIGNED_OUT }
  }
  if (error instanceof ApiError && error.status === 404) {
    return { ...state, status: BoardStatus.NOT_FOUND }
  }
  return { ...state, failed: true }
}

/** Whether a board has ended, so that it stops reading on its own. */
export function isEnded(status: BoardStatus): boolean {
  return status === BoardStatus.SIGNED_OUT || status === BoardStatus.NOT_FOUND
}
