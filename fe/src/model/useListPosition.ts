import { type RefObject, useEffect, useRef } from 'react'
import { currentListPath, keepListPosition, type ListPosition, scrollContainerOf } from './listPosition.ts'

interface ListPositionOptions {
  /** The list's scrolling body, from which the element that actually scrolls is found. */
  body: RefObject<HTMLElement | null>
  /** The position to come back to, or null. */
  remembered: ListPosition | null
  mine: boolean
  count: number
  /** Whether the list is shown, so the position can be applied. */
  ready: boolean
}

/**
 * Keeps the list's position when the page is left (to read a post, for instance) and, when the reader came back with the
 * back button, scrolls to where they were once the posts they had are shown again.
 */
export function useListPosition({ body, remembered, mine, count, ready }: ListPositionOptions) {
  const latest = useRef({ mine, count })
  const restored = useRef(remembered === null)
  useEffect(() => {
    latest.current = { mine, count }
  }, [mine, count])
  useEffect(() => {
    const leave = () => {
      const element = body.current
      if (element !== null) {
        keepListPosition({ path: currentListPath(), ...latest.current, scrollTop: scrollContainerOf(element).scrollTop })
      }
    }
    window.addEventListener('pagehide', leave)
    return () => window.removeEventListener('pagehide', leave)
  }, [body])
  useEffect(() => {
    const element = body.current
    if (!ready || restored.current || element === null || remembered === null) {
      return
    }
    restored.current = true
    requestAnimationFrame(() => {
      scrollContainerOf(element).scrollTop = remembered.scrollTop
    })
  }, [ready, body, remembered])
}
