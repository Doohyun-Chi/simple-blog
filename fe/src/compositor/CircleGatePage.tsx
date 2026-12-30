import { useEffect, useRef, useState } from 'react'
import { Text } from 'design-system'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { acceptCircleInvitation, invitationFailureOf } from '../model/circleApi.ts'
import { circlePathOf } from '../model/route.ts'
import './CircleGatePage.css'

const NO_TOKEN_MESSAGE = '초대 링크가 올바르지 않습니다.'

/** The token of the invitation link, from ?token=...; empty when the link has none. */
function tokenOf(search: string): string {
  return new URLSearchParams(search).get('token') ?? ''
}

/**
 * The page of an invitation link. A signed-in visitor accepts the invitation at once and is taken to the circle; an anonymous one
 * is sent to sign in first, and comes back to this page.
 */
export function CircleGatePage() {
  const token = tokenOf(window.location.search)
  const [failure, setFailure] = useState<string | null>(token === '' ? NO_TOKEN_MESSAGE : null)
  const asked = useRef(false)

  useEffect(() => {
    if (asked.current || token === '') {
      return
    }
    asked.current = true
    acceptCircleInvitation(token)
      .then((circle) => window.location.replace(circlePathOf(circle.slug)))
      .catch((error: unknown) => setFailure(invitationFailureOf(error)))
  }, [token])

  if (failure !== null) {
    return (
      <section className="circle-gate" aria-label="써클 초대">
        <Text variant="heading">초대를 수락하지 못했습니다</Text>
        <StatusMessage>{failure}</StatusMessage>
      </section>
    )
  }
  return <StatusMessage>써클에 참여하는 중…</StatusMessage>
}
