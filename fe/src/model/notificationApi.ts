import { requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import type { Notification, NotificationList, NotificationUnreadCount } from './Notification.ts'

/** The notifications of the signed-in user (be/apispec.yaml, Notifications). */
const NOTIFICATIONS_PATH = '/public/api/v1/notifications'

/** The unread count and the seconds to wait before asking again (operationId: unreadNotificationCount). */
export function unreadNotificationCountOf(signal?: AbortSignal): Promise<NotificationUnreadCount> {
  return requestJson<NotificationUnreadCount>(`${NOTIFICATIONS_PATH}/unread-count`, { signal, credentials: 'include' })
}

/** One page of the notifications, newest first (operationId: listOfNotifications). */
export interface NotificationQuery {
  unread: boolean
  limit: number
  offset: number
}

export function listOfNotifications(query: NotificationQuery, signal?: AbortSignal): Promise<NotificationList> {
  const params = new URLSearchParams({ unread: String(query.unread), limit: String(query.limit), offset: String(query.offset) })
  return requestJson<NotificationList>(`${NOTIFICATIONS_PATH}?${params}`, { signal, credentials: 'include' })
}

/** One notification that is published and belongs to the signed-in user (operationId: notification). */
export function notificationOf(id: number, signal?: AbortSignal): Promise<Notification> {
  return requestJson<Notification>(`${NOTIFICATIONS_PATH}/${id}`, { signal, credentials: 'include' })
}

/** Marks a notification read or unread; the answer is the notification as it is now (operationId: updateNotification). */
export function updateNotificationRead(id: number, read: boolean): Promise<Notification> {
  return requestJson<Notification>(`${NOTIFICATIONS_PATH}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ read }),
    credentials: 'include',
  })
}
