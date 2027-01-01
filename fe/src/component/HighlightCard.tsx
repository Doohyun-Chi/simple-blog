import { IconArticle } from '@tabler/icons-react'
import { Icon, TileCard } from 'design-system'
import type { PostHighlight } from '../model/Highlight.ts'
import { dayOf, PostType, readerSlug } from '../model/Post.ts'
import { contentPath } from '../model/routePath.ts'
import { PostSummaryLikes } from './PostSummaryLikes.tsx'
import './HighlightCard.css'

const EXCERPT_LINES = 3

/** The author and the day, then the likes, which the rank stands on. The cached front-page list cannot say whether the visitor likes the post. */
function Meta({ post }: { post: PostHighlight }) {
  const text = [post.author, dayOf(post.published)].filter((part) => part !== null).join(' · ')
  return <>{text} · <PostSummaryLikes slug={readerSlug(post.slug)} likes={post.likes} liked={post.liked ?? null} /></>
}

interface HighlightCardProps {
  post: PostHighlight
  /** 1 for the most liked. */
  rank: number
}

/**
 * A highlight as a tile: the picture across the top, then its rank and title, the author, day and likes, and the start of its text.
 * The list says the order, so the rank number is hidden from screen readers.
 */
export function HighlightCard({ post, rank }: HighlightCardProps) {
  const title = <><span className="highlight-card-rank" aria-hidden="true">{rank}</span>{post.title}</>
  return (
    <TileCard as="li" title={title} titleAs="h3" href={contentPath(PostType.POST, readerSlug(post.slug))} meta={<Meta post={post} />}
      lines={EXCERPT_LINES}
      {...(post.thumbnail === null
        ? { media: <Icon className="highlight-card-none" icon={IconArticle} size="3em" /> }
        : { image: { src: post.thumbnail, alt: '' } })}>
      {post.excerpt}
    </TileCard>
  )
}
