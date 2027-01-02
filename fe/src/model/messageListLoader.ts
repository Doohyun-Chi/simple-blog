import { MESSAGE_PAGE_SIZE, type Notification } from './Notification.ts'
import { listOfNotifications } from './notificationApi.ts'

/** The most messages one request may ask for; the notifications API takes 1 to 100 (be/apispec.yaml). */
const REQUEST_LIMIT_MAX = 100

export type ListPhase = 'loading' | 'loaded' | 'failed'
export type MorePhase = 'idle' | 'loading' | 'failed'

/** The list of one filter. It is kept with the filter it belongs to, so another filter never sees it. */
export interface ListData {
  forUnread: boolean
  phase: ListPhase
  more: MorePhase
  items: Notification[]
  hasNext: boolean
}

/** The list of one filter, loaded page by page. One loader belongs to one filter: after `stop`, its answers are dropped. */
export interface MessageListLoader {
  /** Loads the first `count` messages; `shown` is the list the reader already sees for this filter, if any. */
  start: (count: number, shown: ListData | null) => void
  /** Stops the loader: its pending requests are ignored and nothing is published again. */
  stop: () => void
  /** Loads the next page, unless one is loading, the list is not loaded, or there is no next page. */
  loadMore: () => void
  /** Replaces a loaded message by its new state; the message stays where it is. */
  replace: (updated: Notification) => void
}

interface LoaderState {
  unread: boolean
  publish: (data: ListData) => void
  /** The list as it was last published, or as it was shown when the loader started. */
  view: ListData
  /** The messages loaded so far, the offset of the next page counts from them. */
  items: Notification[]
  /** One load of the next page at a time. */
  loading: boolean
  stopped: boolean
  controller: AbortController | null
}

export function loadingOf(unread: boolean): ListData {
  return { forUnread: unread, phase: 'loading', more: 'idle', items: [], hasNext: false }
}

/**
 * The messages still matching the filter, which is the offset of the next page (fe/DESIGN.md, paging #13). With the unread filter,
 * a message read meanwhile stays on the list but no longer counts.
 */
export function matchingCountOf(items: Notification[], unread: boolean): number {
  return unread ? items.filter((item) => item.readDate === null).length : items.length
}

/** The messages of a page that the list does not have yet, so a repeated id is shown once. */
export function newOf(current: Notification[], page: Notification[]): Notification[] {
  const seen = new Set(current.map((item) => item.id))
  return page.filter((item) => !seen.has(item.id))
}

/**
 * The first messages of a filter: `count` of them, or fewer when no more follow, asked for at most 100 a request. A message already
 * taken is not taken again, and a page of only such messages moves the offset on (the same rule as `fetchNew`).
 */
export async function messagesFrom(unread: boolean, count: number, signal?: AbortSignal): Promise<{ items: Notification[]; hasNext: boolean }> {
  let items: Notification[] = []
  let hasNext = true
  let offset = 0
  while (hasNext && items.length < count) {
    const limit = Math.min(REQUEST_LIMIT_MAX, count - items.length)
    const list = await listOfNotifications({ unread, limit, offset }, signal)
    const added = newOf(items, list.notifications)
    items = [...items, ...added]
    hasNext = list.hasNext && list.notifications.length > 0
    offset = added.length > 0 ? items.length : offset + list.notifications.length
  }
  return { items, hasNext }
}

/** Publishes a list of this filter and keeps it as the view the next partial update starts from. */
function show(state: LoaderState, data: ListData): void {
  state.view = data
  state.publish(data)
}

/**
 * Fetches pages from `offset` until one brings a message the list does not have, or the last page comes. A page of repeated
 * messages (when 20 or more new ones arrived meanwhile) is passed over, so the offset always moves on.
 */
async function fetchNewFrom(state: LoaderState, start: number): Promise<{ added: Notification[]; hasNext: boolean } | null> {
  let offset = start
  for (;;) {
    const list = await listOfNotifications({ unread: state.unread, limit: MESSAGE_PAGE_SIZE, offset })
    if (state.stopped) {
      return null
    }
    const added = newOf(state.items, list.notifications)
    if (added.length > 0 || !list.hasNext || list.notifications.length === 0) {
      return { added, hasNext: list.hasNext && list.notifications.length > 0 }
    }
    offset += list.notifications.length
  }
}

function startLoad(state: LoaderState, count: number, shown: ListData | null): void {
  state.view = shown ?? loadingOf(state.unread)
  state.items = []
  state.loading = false
  const controller = new AbortController()
  state.controller = controller
  messagesFrom(state.unread, count, controller.signal)
    .then((list) => {
      if (!state.stopped) {
        state.items = list.items
        show(state, { forUnread: state.unread, phase: 'loaded', more: 'idle', items: list.items, hasNext: list.hasNext })
      }
    })
    .catch(() => {
      if (!state.stopped) {
        show(state, { ...loadingOf(state.unread), phase: 'failed' })
      }
    })
}

function canLoadMore(view: ListData, loading: boolean): boolean {
  return view.phase === 'loaded' && view.more !== 'loading' && view.hasNext && !loading
}

/** The next page came: its new messages join the list, unless the loader was stopped meanwhile. */
function onMorePage(state: LoaderState, result: { added: Notification[]; hasNext: boolean } | null): void {
  state.loading = false
  if (result !== null && !state.stopped) {
    state.items = [...state.items, ...result.added]
    show(state, { ...state.view, items: state.items, hasNext: result.hasNext, more: 'idle' })
  }
}

function onMoreFailed(state: LoaderState): void {
  state.loading = false
  if (!state.stopped) {
    show(state, { ...state.view, more: 'failed' })
  }
}

function loadMoreOf(state: LoaderState): void {
  if (!canLoadMore(state.view, state.loading)) {
    return
  }
  state.loading = true
  show(state, { ...state.view, more: 'loading' })
  fetchNewFrom(state, matchingCountOf(state.items, state.unread))
    .then((result) => onMorePage(state, result))
    .catch(() => onMoreFailed(state))
}

function replaceIn(state: LoaderState, updated: Notification): void {
  state.items = state.items.map((item) => (item.id === updated.id ? updated : item))
  show(state, { ...state.view, items: state.items })
}

function stopLoad(state: LoaderState): void {
  state.stopped = true
  state.controller?.abort()
}

/** A loader for one filter; it publishes each change of its list through `publish`, and it is created again for another filter. */
export function createMessageListLoader(unread: boolean, publish: (data: ListData) => void): MessageListLoader {
  const state: LoaderState = { unread, publish, view: loadingOf(unread), items: [], loading: false, stopped: false, controller: null }
  return {
    start: (count, shown) => startLoad(state, count, shown),
    stop: () => stopLoad(state),
    loadMore: () => loadMoreOf(state),
    replace: (updated) => replaceIn(state, updated),
  }
}
