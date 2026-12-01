import { useSyncExternalStore } from 'react'

/** Whether the screen matches a CSS media query, such as `(min-width: 64em)`, following it as the window resizes. */
export function useMatchesMedia(query: string): boolean {
  return useSyncExternalStore(
    (onChange) => {
      const list = window.matchMedia(query)
      list.addEventListener('change', onChange)
      return () => list.removeEventListener('change', onChange)
    },
    () => window.matchMedia(query).matches,
  )
}
