import { useCallback, useEffect, useRef, useState } from 'react'
import { identity } from './identityApi.ts'

/** How often at most the backend is asked; well inside the backend's 24 hour session timeout. */
const KEEP_ALIVE_INTERVAL_MS = 5 * 60 * 1000

/**
 * Keeps the session alive while the writer is busy in the editor. The backend ends a session after 24 hours without
 * a request, and writing a long post sends none, so `touch` (call it on every edit) asks who is signed in, at most
 * once per interval, which starts the 24 hours again. `expired` is true once that answer says nobody is signed in any more,
 * or after `expire`, which a refused save calls. While it is true, coming back to this tab asks again, so signing in
 * again in another tab ends it without anything being typed.
 */
export function useSessionKeepAlive(): { touch: () => void; expire: () => void; expired: boolean } {
  const [expired, updateExpired] = useState(false)
  const lastAsked = useRef(0)
  const asking = useRef(false)
  const expire = useCallback(() => updateExpired(true), [])

  function verify() {
    if (asking.current) {
      return
    }
    asking.current = true
    identity()
      .then((who) => {
        updateExpired(who === null)
        lastAsked.current = who === null ? 0 : Date.now()
      })
      .catch((error: unknown) => console.error(error))
      .finally(() => {
        asking.current = false
      })
  }

  function touch() {
    if (Date.now() - lastAsked.current >= KEEP_ALIVE_INTERVAL_MS) {
      verify()
    }
  }

  useEffect(() => {
    if (!expired) {
      return
    }
    const onReturn = () => document.visibilityState === 'visible' && verify()
    window.addEventListener('focus', onReturn)
    document.addEventListener('visibilitychange', onReturn)
    return () => {
      window.removeEventListener('focus', onReturn)
      document.removeEventListener('visibilitychange', onReturn)
    }
  }, [expired])

  return { touch, expire, expired }
}
