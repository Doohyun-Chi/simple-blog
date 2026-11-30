import { useCallback, useState } from 'react'

export interface InView {
  /** The ref callback of the element to watch. */
  watch: (element: HTMLElement | null) => (() => void) | undefined
  /** Whether any of the element shows on the screen; true until it is first seen not to. */
  inView: boolean
}

/** Whether an element shows on the screen, kept up to date as the page or a box around it scrolls. */
export function useInView(): InView {
  const [inView, updateInView] = useState(true)
  const watch = useCallback((element: HTMLElement | null) => {
    if (element === null) {
      return undefined
    }
    const observer = new IntersectionObserver(([entry]) => updateInView(entry.isIntersecting))
    observer.observe(element)
    return () => observer.disconnect()
  }, [])
  return { watch, inView }
}
