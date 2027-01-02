import { IconBell } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import type { RefObject } from 'react'
import { badgeTextOf, countLabelOf } from '../model/Notification.ts'
import { startSignIn } from '../model/signIn.ts'
import { useBellLayer } from '../model/useBellLayer.ts'
import { NotificationLayer } from './NotificationLayer.tsx'
import './NotificationBell.css'

/** The bell while the session is still being checked: it keeps its place and does nothing. */
function CheckingBell() {
  return (
    <span className="notification-bell" inert>
      <IconButton className="notification-bell-button notification-bell-checking" icon={IconBell} label="알림" variant="ghost"
        size="sm" onClick={() => undefined} />
    </span>
  )
}

/** The dimmed bell of a visitor who is not signed in: it starts the sign-in. */
function SignedOutBell({ wrapper }: { wrapper: RefObject<HTMLSpanElement | null> }) {
  return (
    <span className="notification-bell" ref={wrapper}>
      <IconButton className="notification-bell-button dimmed" icon={IconBell} label="알림, 로그인이 필요합니다" variant="ghost"
        size="sm" onClick={startSignIn} />
    </span>
  )
}

interface SignedInBellProps {
  count: number
  open: boolean
  wrapper: RefObject<HTMLSpanElement | null>
  onToggle: () => void
  onClose: () => void
}

/** The bell of a signed-in visitor: the unread count on its badge, and the layer it opens. */
function SignedInBell({ count, open, wrapper, onToggle, onClose }: SignedInBellProps) {
  const label = count === 0 ? '알림' : `알림, 읽지 않음 ${countLabelOf(count)}`
  return (
    <span className="notification-bell" ref={wrapper}>
      <IconButton className="notification-bell-button" icon={IconBell} label={label} variant="ghost" size="sm" onClick={onToggle} />
      {count > 0 && <span className="notification-badge" aria-hidden="true">{badgeTextOf(count)}</span>}
      {open && <NotificationLayer onClose={onClose} />}
    </span>
  )
}

interface NotificationBellProps {
  /**
   * Whether the visitor is signed in: null while the session is still being checked, when the bell keeps its place empty. A visitor who
   * is not signed in sees the dimmed bell, which starts the sign-in.
   */
  signedIn: boolean | null
}

/** The bell in the header: the unread count on its badge, and the layer it opens (fe/DESIGN.md, 알림 아이콘). */
export function NotificationBell({ signedIn }: NotificationBellProps) {
  const bell = useBellLayer(signedIn)
  if (signedIn === null) {
    return <CheckingBell />
  }
  if (!bell.loggedIn) {
    return <SignedOutBell wrapper={bell.wrapper} />
  }
  return (
    <SignedInBell count={bell.unread.count} open={bell.open} wrapper={bell.wrapper} onToggle={bell.toggle} onClose={bell.close} />
  )
}
