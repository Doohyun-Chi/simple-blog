/**
 * A notification of the signed-in user as be/apispec.yaml (Notification) answers it. The times are KST, as the server writes them.
 */
export interface Notification {
  id: number
  /** A fixed phrase for the sort of notification, plain text. */
  title: string
  /** Markdown made by the server: its links are paths of this site and its names are escaped. */
  message: string
  createdDate: string
  /** Null while the notification is unread. */
  readDate: string | null
}

/** The answer of the unread count: the count, not capped, and the seconds to wait before asking again. */
export interface NotificationUnreadCount {
  count: number
  nextPollSeconds: number
}

/** One page of notifications, and whether one more matches after it. */
export interface NotificationList {
  notifications: Notification[]
  hasNext: boolean
}

/** How many messages one page of the message list loads (fe/DESIGN.md, 메시지 함). */
export const MESSAGE_PAGE_SIZE = 20

/** How many unread notifications the layer lists (fe/DESIGN.md, 알림 레이어). */
export const LAYER_SIZE = 10

/** The count on the badge: 1 to 9 as they are, 10 and more as `10+`. */
export function badgeTextOf(count: number): string {
  return count >= 10 ? '10+' : String(count)
}

/** The count in the bell's name: `3개`, and `10개 이상` from 10 on. */
export function countLabelOf(count: number): string {
  return count >= 10 ? '10개 이상' : `${count}개`
}

/** A time as the server writes it, such as `2027-01-02T16:30:00`, shown to the minute: `2027-01-02 16:30`. */
export function timeTextOf(value: string): string {
  return value.replace('T', ' ').slice(0, 16)
}

/**
 * The message as one line of text, for the list: the links are shown as their text, and the backslashes the server added to escape
 * the names are taken away.
 */
export function previewOf(message: string): string {
  return message
    .replace(/\[((?:\\.|[^\]\\])*)\]\([^)]*\)/g, '$1')
    .replace(/\\(.)/g, '$1')
    .replace(/\s+/g, ' ')
    .trim()
}
