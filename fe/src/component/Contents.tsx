import type { ReactNode } from 'react'
import './Contents.css'

interface ContentsProps {
  /** The reading area, taking all the space the info area leaves. */
  children?: ReactNode
  /** The info area on the right. Without it the reading area takes the whole content area. */
  aside?: ReactNode
  /** A column left of the reading area, such as the side ad. It brings its own width. */
  side?: ReactNode
  /** Shown above the reading area and scrolling with it, such as the top ad on mobile. It may span the side padding. */
  top?: ReactNode
}

/**
 * The content area from fe/DESIGN.md: the reading area in the middle and, when given, a side column on the left and the info
 * area on the right.
 */
export function Contents({ children, aside, side, top }: ContentsProps) {
  return (
    <div className="contents">
      {side}
      {top}
      <main className="contents-body">{children}</main>
      {aside && <aside className="contents-aside" aria-label="최근 글">{aside}</aside>}
    </div>
  )
}
