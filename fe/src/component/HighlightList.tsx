import { Fragment, type ReactNode, useRef, useState } from 'react'
import { CardGrid } from 'design-system'
import type { PostHighlight } from '../model/Highlight.ts'
import { useHighlightCardLayout } from '../model/highlightLayout.ts'
import { currentListPath, rememberedListPosition } from '../model/listPosition.ts'
import { useListPosition } from '../model/useListPosition.ts'
import { HighlightCard } from './HighlightCard.tsx'
import { PostSummaryAd } from './PostSummaryAd.tsx'
import './HighlightList.css'

interface HighlightListProps {
  posts: PostHighlight[]
  /** The In-feed ad before the first highlight, as on the recent posts; none shows no ad. */
  feedAd?: ReactNode
}

/** The highlights as cards in as many columns as fit, ranked from 1. Coming back with the back button restores the scroll position. */
export function HighlightList({ posts, feedAd }: HighlightListProps) {
  const layout = useHighlightCardLayout()
  const body = useRef<HTMLDivElement>(null)
  const [remembered] = useState(() => rememberedListPosition(currentListPath()))
  useListPosition({ body, remembered, mine: false, count: posts.length, ready: true })
  return (
    <section className="highlight-list" aria-label="주목할 글">
      <div className="highlight-list-body" ref={body}>
        <CardGrid as="ol" minColumnWidth="20rem" gap={layout.gap}>
          {posts.map((post, index) => (
            <Fragment key={post.id}>
              <PostSummaryAd ad={feedAd} index={index} />
              <HighlightCard post={post} rank={index + 1} layout={layout} />
            </Fragment>
          ))}
        </CardGrid>
      </div>
    </section>
  )
}
