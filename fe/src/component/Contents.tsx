import type { ReactNode } from 'react'
import { AsideArea } from './AsideArea.tsx'
import './Contents.css'

interface ContentsProps {
  /** The reading area, taking all the space the info area leaves. */
  children?: ReactNode
  /** The info area on the right, which the reader can hide. Without it the reading area takes the whole content area. */
  aside?: ReactNode
  /** A column left of the reading area, such as the side ad. It brings its own width. */
  side?: ReactNode
  /** Whether the scrollbar of the reading area sits at the window edge, as on a page without the info area. */
  flush?: boolean
}

/**
 * The content area from fe/DESIGN.md: the reading area in the middle and, when given, a side column on the left and the info
 * area on the right.
 */
export function Contents({ children, aside, side, flush = false }: ContentsProps) {
  return (
    <div className={flush ? 'contents contents-flush' : 'contents'}>
      {side}
      <main className="contents-body">{children}</main>
      {aside && <AsideArea>{aside}</AsideArea>}
    </div>
  )
}
