import { useEffect, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { CircleInvitationView } from './CircleInvitation.ts'
import { acceptCircleInvitation, invitationFailureOf, showCircleInvitation } from './circleApi.ts'

/** Where the page stands: the invitation is being looked at, could not be (with the reason, and whether it is gone for good), or is shown. */
export type InvitationScreen =
  | { phase: 'loading' }
  | { phase: 'failed'; message: string; gone: boolean }
  | { phase: 'shown'; view: CircleInvitationView }

const NO_TOKEN_MESSAGE = '초대 링크가 올바르지 않습니다.'

/** Whether the invitation is gone for good: the token is unknown (404), or used or expired (410). */
function isGone(error: unknown): boolean {
  return error instanceof ApiError && (error.status === 404 || error.status === 410)
}

/**
 * The invitation of the link as the requester sees it, and joining it. A join that fails shows its reason and looks at the invitation
 * again, so the page shows the state that matches. `onJoined` gets the slug of the circle that was joined.
 */
export function useCircleInvitation(token: string, onJoined: (slug: string) => void) {
  const [screen, updateScreen] = useState<InvitationScreen>(
    token === '' ? { phase: 'failed', message: NO_TOKEN_MESSAGE, gone: true } : { phase: 'loading' })
  const [reloads, updateReloads] = useState(0)
  const [joining, updateJoining] = useState(false)
  const [joinFailure, updateJoinFailure] = useState<string | null>(null)

  useEffect(() => {
    if (token === '') {
      return
    }
    const controller = new AbortController()
    showCircleInvitation(token, controller.signal)
      .then((view) => updateScreen({ phase: 'shown', view }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          updateScreen({ phase: 'failed', message: invitationFailureOf(error), gone: isGone(error) })
        }
      })
    return () => controller.abort()
  }, [token, reloads])

  function join() {
    if (joining) {
      return
    }
    updateJoining(true)
    updateJoinFailure(null)
    acceptCircleInvitation(token)
      .then((circle) => onJoined(circle.slug))
      .catch((error: unknown) => {
        updateJoinFailure(invitationFailureOf(error))
        updateReloads((count) => count + 1)
      })
      .finally(() => updateJoining(false))
  }

  return { screen, joining, joinFailure, join }
}
