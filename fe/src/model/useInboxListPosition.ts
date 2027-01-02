import { type RefObject, useState } from 'react'
import { currentListPath, type ListPosition, rememberedListPosition } from './listPosition.ts'
import { useListPosition } from './useListPosition.ts'
import { MESSAGE_PAGE_SIZE } from './Notification.ts'

/**
 * The position the reader left the inbox with, read once per page: back to the inbox shows as many messages and the same place.
 * `startCount` is how many the first load takes: that count when it comes back, and never less than the first page of 20.
 */
export function useRememberedInbox(): { remembered: ListPosition | null; startCount: number } {
  const [remembered] = useState(() => rememberedListPosition(currentListPath()))
  return { remembered, startCount: Math.max(remembered?.count ?? 0, MESSAGE_PAGE_SIZE) }
}

interface InboxListPositionOptions {
  /** The page's scrolling body. */
  body: RefObject<HTMLElement | null>
  remembered: ListPosition | null
  /** The message open in place, or null. */
  openId: number | null
  /** Whether the open message is in the list; when it is not (read meanwhile, or opened from its address), it shows above the list. */
  openListed: boolean
  phase: 'loading' | 'loaded' | 'failed'
  count: number
}

/**
 * Keeps the inbox's place when the page is left and scrolls back to it on the way back. An open message that the list does not hold
 * is shown above the list, so that case goes to the top of the page (fe/DESIGN.md, 메시지 함).
 */
export function useInboxListPosition({ body, remembered, openId, openListed, phase, count }: InboxListPositionOptions): void {
  const shownAtTop = remembered !== null && openId !== null && !openListed
  const restored = shownAtTop ? { ...remembered, scrollTop: 0 } : remembered
  useListPosition({ body, remembered: restored, mine: false, count, ready: phase === 'loaded' })
}
