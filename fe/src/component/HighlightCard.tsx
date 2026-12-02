import type { ReactNode } from 'react'
import { IconArticle } from '@tabler/icons-react'
import { Card, Icon } from 'design-system'
import type { PostHighlight } from '../model/Highlight.ts'
import type { HighlightCardLayout } from '../model/highlightLayout.ts'
import { dayOf, PostType, readerSlug } from '../model/Post.ts'
import { contentPath } from '../model/route.ts'
import { PostSummaryLikes } from './PostSummaryLikes.tsx'
import './HighlightCard.css'

const EXCERPT_LINES = 3

/** The meta line: the author and the day when the layout has room for them, always the likes, which the rank stands on. */
function metaOf(post: PostHighlight, detailed: boolean): ReactNode {
  const likes = <PostSummaryLikes likes={post.likes} liked={false} />
  if (!detailed) {
    return likes
  }
  const text = [post.author, dayOf(post.published)].filter((part) => part !== null).join(' · ')
  return <>{text} · {likes}</>
}

interface HighlightCardProps {
  post: PostHighlight
  /** 1 for the most liked. */
  rank: number
  layout: HighlightCardLayout
}

/** A highlight as a card of the post list: its rank before the title (the list says the order, so the number is hidden), its likes, and the start of its text where there is room. */
export function HighlightCard({ post, rank, layout }: HighlightCardProps) {
  const { mediaWidth, mediaPosition, mediaRatio, titleLines, detailed } = layout
  return (
    <Card as="li" leading={<span aria-hidden="true">{rank}</span>} title={post.title} titleAs="h3" titleLines={titleLines}
      href={contentPath(PostType.POST, readerSlug(post.slug))} meta={metaOf(post, detailed)} mediaWidth={mediaWidth}
      mediaPosition={mediaPosition} mediaRatio={mediaRatio} lines={EXCERPT_LINES}
      {...(post.thumbnail === null
        ? { media: <Icon className="highlight-card-none" icon={IconArticle} size="3em" /> }
        : { image: { src: post.thumbnail, alt: '' } })}>
      {detailed ? post.excerpt : undefined}
    </Card>
  )
}
