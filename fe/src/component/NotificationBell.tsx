import { IconBell } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { useEffect, useRef, useState, useSyncExternalStore } from 'react'
import { badgeTextOf, countLabelOf } from '../model/Notification.ts'
import { startSignIn } from '../model/signIn.ts'
import { useUnreadCountPolling } from '../model/useUnreadCountPolling.ts'
import { subscribeUnread, unreadSnapshot } from '../model/unreadCountStore.ts'
import { NotificationLayer } from './NotificationLayer.tsx'
import './NotificationBell.css'

interface NotificationBellProps {
  /**
   * Whether the visitor is signed in: null while the session is still being checked, when the bell keeps its place empty. A visitor who
   * is not signed in sees the dimmed bell, which starts the sign-in.
   */
  signedIn: boolean | null
}

/** The bell in the header: the unread count on its badge, and the layer it opens (fe/DESIGN.md, 알림 아이콘). */
export function NotificationBell({ signedIn }: NotificationBellProps) {
  const unread = useSyncExternalStore(subscribeUnread, unreadSnapshot)
  const [open, setOpen] = useState(false)
  const wrapper = useRef<HTMLSpanElement>(null)
  const focusInLayer = useRef(false)
  useUnreadCountPolling(signedIn === true)
  const loggedIn = signedIn === true && unread.status !== 'signedOut'

  // An expired login closes the layer, whichever request found it out, so that it does not open again by itself after a new sign-in.
  if (open && !loggedIn) {
    setOpen(false)
  }
  // Focus that was inside the layer goes back to the icon, as Esc does, when the login expires; an icon that kept the focus is left
  // alone. The flag is cleared on the commit that closed the layer, whatever closed it, so a normal close cannot leave it set for a later
  // expiry. It is not cleared in the listener's cleanup: React runs that before this effect, which would lose the focus of the expiry.
  useEffect(() => {
    if (!loggedIn && focusInLayer.current) {
      wrapper.current?.querySelector<HTMLButtonElement>('button')?.focus()
    }
    if (!open) {
      focusInLayer.current = false
    }
  })

  useEffect(() => {
    if (!open) {
      return undefined
    }
    const onPointerDown = (event: PointerEvent) => {
      if (!wrapper.current?.contains(event.target as Node)) {
        setOpen(false)
      }
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false)
        wrapper.current?.querySelector<HTMLButtonElement>('button')?.focus()
      }
    }
    const onFocusIn = (event: FocusEvent) => {
      focusInLayer.current = event.target instanceof Element && event.target.closest('.notification-layer') !== null
    }
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    document.addEventListener('focusin', onFocusIn)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
      document.removeEventListener('focusin', onFocusIn)
    }
  }, [open])

  if (signedIn === null) {
    return (
      <span className="notification-bell" inert>
        <IconButton className="notification-bell-button notification-bell-checking" icon={IconBell} label="알림" variant="ghost"
          size="sm" onClick={() => undefined} />
      </span>
    )
  }
  if (!loggedIn) {
    return (
      <span className="notification-bell" ref={wrapper}>
        <IconButton className="notification-bell-button dimmed" icon={IconBell} label="알림, 로그인이 필요합니다" variant="ghost"
          size="sm" onClick={startSignIn} />
      </span>
    )
  }
  const label = unread.count === 0 ? '알림' : `알림, 읽지 않음 ${countLabelOf(unread.count)}`
  return (
    <span className="notification-bell" ref={wrapper}>
      <IconButton className="notification-bell-button" icon={IconBell} label={label} variant="ghost" size="sm"
        onClick={() => setOpen((value) => !value)} />
      {unread.count > 0 && <span className="notification-badge" aria-hidden="true">{badgeTextOf(unread.count)}</span>}
      {open && <NotificationLayer onClose={() => setOpen(false)} />}
    </span>
  )
}
