import { CardGrid } from 'design-system'
import { HIGHLIGHT_SKELETON_COUNT } from '../model/Highlight.ts'
import './HighlightSkeleton.css'

/** The places of the highlight cards while they load, so switching tabs does not shift the layout. */
export function HighlightSkeleton() {
  return (
    <CardGrid as="ol" className="highlight-skeleton" minColumnWidth="20rem" aria-busy="true" aria-label="불러오는 중">
      {Array.from({ length: HIGHLIGHT_SKELETON_COUNT }, (_, index) => <li key={index} className="highlight-skeleton-card" />)}
    </CardGrid>
  )
}
