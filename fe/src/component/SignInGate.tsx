import { type ReactNode, useEffect } from 'react'
import type { SessionState } from '../model/Identity.ts'
import { startSignIn } from '../model/signIn.ts'
import { StatusMessage } from './StatusMessage.tsx'

/**
 * Writing, revising, bookmarks and the user's own page need a signed-in visitor. An anonymous one is sent to sign in from this
 * very page, which the backend returns to afterwards (fe/DESIGN.md, 로그인이 필요한 화면; D-22).
 */
export function SignInGate({ session, children }: { session: SessionState; children: ReactNode }) {
  const anonymous = session.status === 'anonymous'
  useEffect(() => {
    if (anonymous) {
      startSignIn()
    }
  }, [anonymous])
  switch (session.status) {
    case 'loading':
      return <StatusMessage>확인 중…</StatusMessage>
    case 'anonymous':
      return <StatusMessage>로그인으로 이동합니다…</StatusMessage>
    case 'signedIn':
      return children
  }
}
