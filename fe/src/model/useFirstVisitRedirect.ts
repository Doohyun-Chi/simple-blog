import { useEffect } from 'react'
import type { SessionState } from './Identity.ts'
import { USER_PATH } from './routePath.ts'
import { isFirstVisit, type UserSetting } from './UserSetting.ts'
import { userSetting } from './userApi.ts'
import { useRemote } from './useRemote.ts'

/** Set once the visitor has been sent to the personalization page, so a first visit sends them there only once per tab. */
const SENT_KEY = 'personalization-offered'

function remembered(): boolean {
  try {
    return sessionStorage.getItem(SENT_KEY) !== null
  } catch {
    return true
  }
}

function remember() {
  try {
    sessionStorage.setItem(SENT_KEY, 'yes')
  } catch {
    // Without storage the visitor is simply not sent.
  }
}

/**
 * A signed-in user who has saved nothing is sent to the personalization page once, unless already there. The backend already
 * sends a new user there after the sign-in, with their `returnTo`; this covers a session that did not go through it.
 */
export function useFirstVisitRedirect(session: SessionState, onUserPage: boolean): void {
  const email = session.status === 'signedIn' ? session.email : null
  const setting = useRemote<UserSetting | null>(`user:${email ?? ''}`, (signal) =>
    (email === null ? Promise.resolve(null) : userSetting(signal)))
  const firstVisit = setting.state === 'loaded' && setting.value !== null && isFirstVisit(setting.value)
  useEffect(() => {
    if (firstVisit && !onUserPage && !remembered()) {
      remember()
      window.location.assign(USER_PATH)
    }
  }, [firstVisit, onUserPage])
}
