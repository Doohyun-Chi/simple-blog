/** What the post list keeps when the reader leaves it, to show the same place when they come back. */
export interface ListPosition {
  /** The path and query of the list, so a position is only used for the same list. */
  path: string
  /** Whether 내 글만 was checked. */
  mine: boolean
  /** How many posts were shown. */
  count: number
  /** How far the list was scrolled, in pixels. */
  scrollTop: number
}

const POSITION_STORAGE_PREFIX = 'post-list-position:'

/** The storage key of the position of the list at this path, so each list keeps its own and a circle does not mix with the front page. */
function storageKeyOf(path: string): string {
  return `${POSITION_STORAGE_PREFIX}${path}`
}

/** The path and query of the page being shown. */
export function currentListPath(): string {
  return `${window.location.pathname}${window.location.search}`
}

/** Keeps the position for this tab only; nothing is kept when the storage cannot be written. */
export function keepListPosition(position: ListPosition): void {
  try {
    window.sessionStorage.setItem(storageKeyOf(position.path), JSON.stringify(position))
  } catch {
    // The position just is not kept.
  }
}

/** Whether this page was reached with the browser's back or forward button. */
function cameBack(): boolean {
  const navigation = performance.getEntriesByType('navigation')[0] as PerformanceNavigationTiming | undefined
  return navigation?.type === 'back_forward'
}

function storedPosition(path: string): ListPosition | null {
  try {
    const stored = window.sessionStorage.getItem(storageKeyOf(path))
    return stored === null ? null : (JSON.parse(stored) as ListPosition)
  } catch {
    return null
  }
}

/**
 * Where the reading of the position stands: not read yet, read in this task (React calls a state initializer twice in development,
 * so the second call gets the same answer), or done. Only the first list of a page load comes back to its position.
 */
let readState: 'unread' | 'sameTask' | 'done' = 'unread'
let firstRead: ListPosition | null = null

/** The position kept for this list, when the reader came back to it with the back button; null otherwise. Read once per page. */
export function rememberedListPosition(path: string): ListPosition | null {
  if (readState === 'done') {
    return null
  }
  if (readState === 'sameTask') {
    return firstRead
  }
  const position = cameBack() ? storedPosition(path) : null
  firstRead = position?.path === path ? position : null
  readState = 'sameTask'
  setTimeout(() => {
    readState = 'done'
  }, 0)
  return firstRead
}

/** The element that scrolls the list: the nearest of it and its ancestors whose content overflows, else the page. */
export function scrollContainerOf(element: HTMLElement): HTMLElement {
  for (let node: HTMLElement | null = element; node !== null; node = node.parentElement) {
    const overflow = getComputedStyle(node).overflowY
    if ((overflow === 'auto' || overflow === 'scroll') && node.scrollHeight > node.clientHeight) {
      return node
    }
  }
  return (document.scrollingElement as HTMLElement | null) ?? document.documentElement
}
