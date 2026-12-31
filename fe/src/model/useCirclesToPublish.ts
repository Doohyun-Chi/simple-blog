import { useEffect, useState } from 'react'
import { type Circle, CirclePermission } from './Circle.ts'
import { listOfCircles } from './circleApi.ts'
import { hasPermission } from './circleRules.ts'

/** The circles the requester may publish to: loading, failed, or the circles with PUBLISH. */
export type CirclesToPublish =
  | { phase: 'loading' }
  | { phase: 'failed' }
  | { phase: 'ready'; circles: Circle[]; joined: Circle[] }

/** The circles the signed-in user may publish a post to (PUBLISH), from GET /circles. */
export function useCirclesToPublish(): CirclesToPublish {
  const [state, updateState] = useState<CirclesToPublish>({ phase: 'loading' })
  useEffect(() => {
    const controller = new AbortController()
    listOfCircles(controller.signal)
      .then((list) => updateState({
        phase: 'ready',
        circles: list.circles.filter((circle) => hasPermission(circle, CirclePermission.PUBLISH)),
        joined: list.circles,
      }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          console.error(error)
          updateState({ phase: 'failed' })
        }
      })
    return () => controller.abort()
  }, [])
  return state
}
