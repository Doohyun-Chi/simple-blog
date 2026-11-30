import { IconArrowUp } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { type RefObject, useEffect, useState } from 'react'
import { scrollContainerOf } from '../model/listPosition.ts'
import './BackToTop.css'

/** How far the list must be scrolled, in pixels, before 맨 위로 is shown. */
const SHOWN_AFTER = 600

/** 맨 위로 at the lower right once the list is scrolled down: it scrolls the list back to its first post. */
export function BackToTop({ body }: { body: RefObject<HTMLElement | null> }) {
  const [shown, updateShown] = useState(false)
  useEffect(() => {
    // Scroll events do not bubble, but they can be caught on the way down, whichever element scrolls the list.
    const check = () => {
      const element = body.current
      updateShown(element !== null && scrollContainerOf(element).scrollTop > SHOWN_AFTER)
    }
    document.addEventListener('scroll', check, { capture: true, passive: true })
    return () => document.removeEventListener('scroll', check, { capture: true })
  }, [body])
  if (!shown) {
    return null
  }
  return (
    <IconButton className="back-to-top" icon={IconArrowUp} label="맨 위로"
      onClick={() => body.current !== null && scrollContainerOf(body.current).scrollTo({ top: 0, behavior: 'smooth' })} />
  )
}
