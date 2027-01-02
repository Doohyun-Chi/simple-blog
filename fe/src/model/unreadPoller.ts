import { ApiError } from './apiClient.ts'
import { unreadNotificationCountOf } from './notificationApi.ts'
import { applyUnreadCount, changeMarker, markSignedOut, unreadSnapshot } from './unreadCountStore.ts'

/** The timer and the request on the way of one poller. */
interface PollState {
  timer: number | undefined
  inFlight: AbortController | undefined
}

/** Asks for the unread count at the interval the server gives; see `useUnreadCountPolling`. */
export interface UnreadPoller {
  /** Asks at once. */
  start: () => void
  /** Cancels the timer and the request on the way. */
  stop: () => void
  /** Asks at once when the tab is shown again, and stops while it is hidden. */
  onVisibilityChange: () => void
}

function stopPolling(state: PollState): void {
  window.clearTimeout(state.timer)
  state.inFlight?.abort()
}

function schedule(state: PollState, seconds: number): void {
  window.clearTimeout(state.timer)
  state.timer = window.setTimeout(() => void ask(state), seconds * 1000)
}

/** A failed ask keeps the last count and asks again at the interval it had; a refusal with 401 ends the polling. */
function onAskFailed(state: PollState, controller: AbortController, error: unknown): void {
  if (controller.signal.aborted) {
    return
  }
  if (error instanceof ApiError && error.status === 401) {
    markSignedOut()
    return
  }
  schedule(state, unreadSnapshot().pollSeconds)
}

async function ask(state: PollState): Promise<void> {
  if (document.visibilityState !== 'visible') {
    return
  }
  const controller = new AbortController()
  state.inFlight = controller
  const askedAt = changeMarker()
  try {
    const answer = await unreadNotificationCountOf(controller.signal)
    applyUnreadCount(answer, askedAt)
    schedule(state, answer.nextPollSeconds)
  } catch (error) {
    onAskFailed(state, controller, error)
  }
}

/** The poller of one signed-in visitor: it pauses while the tab is hidden and asks again when it is shown. */
export function createUnreadPoller(): UnreadPoller {
  const state: PollState = { timer: undefined, inFlight: undefined }
  return {
    start: () => void ask(state),
    stop: () => stopPolling(state),
    onVisibilityChange: () => {
      if (document.visibilityState === 'visible') {
        window.clearTimeout(state.timer)
        void ask(state)
      } else {
        stopPolling(state)
      }
    },
  }
}
