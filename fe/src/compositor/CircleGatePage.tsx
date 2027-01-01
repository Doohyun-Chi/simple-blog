import { useState } from 'react'
import { CircleInvitationFailure, CircleInvitationPanel } from '../component/CircleInvitationPanel.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { googleLoginUrl, logout, returnPathOf } from '../model/identityApi.ts'
import { circlePathOf } from '../model/routePath.ts'
import { useCircleInvitation } from '../model/useCircleInvitation.ts'
import './CircleGatePage.css'

/** The token of the invitation link, from ?token=...; empty when the link has none. */
function tokenOf(search: string): string {
  return new URLSearchParams(search).get('token') ?? ''
}

interface CircleGatePageProps {
  /** Whether the visitor is signed in; null while the session is still being checked. */
  signedIn: boolean | null
}

/**
 * The page of an invitation link, open without a sign-in. It joins only when the visitor presses 참여하기: an anonymous visitor is sent to
 * sign in and comes back to this page with the token, where the button is pressed again. Switching the account signs out first; when
 * the sign-out fails the page stays and says so.
 */
export function CircleGatePage({ signedIn }: CircleGatePageProps) {
  const { screen, joining, joinFailure, join } = useCircleInvitation(tokenOf(window.location.search),
    (slug) => window.location.replace(circlePathOf(slug)))
  const [logoutFailure, updateLogoutFailure] = useState<string | null>(null)

  function press() {
    if (signedIn === true) {
      join()
    } else if (signedIn === false) {
      window.location.assign(googleLoginUrl(returnPathOf(window.location)))
    }
  }

  function switchAccount() {
    updateLogoutFailure(null)
    logout()
      .then(() => window.location.assign(googleLoginUrl(returnPathOf(window.location), true)))
      .catch(() => updateLogoutFailure('로그아웃하지 못했습니다. 다시 시도해 주세요.'))
  }

  return (
    <section className="circle-gate" aria-label="써클 초대">
      {screen.phase === 'loading' && <StatusMessage>불러오는 중…</StatusMessage>}
      {screen.phase === 'failed' && <CircleInvitationFailure message={screen.message} gone={screen.gone} />}
      {screen.phase === 'shown' && (
        <CircleInvitationPanel view={screen.view} ready={signedIn !== null} joining={joining} joinFailure={joinFailure}
          onJoin={press} onSwitchAccount={switchAccount} />
      )}
      {logoutFailure !== null && <StatusMessage>{logoutFailure}</StatusMessage>}
    </section>
  )
}
