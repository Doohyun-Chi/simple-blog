import { IconArticle } from '@tabler/icons-react'
import { Icon, TileCard } from 'design-system'
import { useLikeSwitch } from '../model/useLikeSwitch.ts'
import type { PostHighlight } from '../model/Highlight.ts'
import { dayOf, PostType, readerSlug } from '../model/Post.ts'
import { contentPath } from '../model/route.ts'
import './HighlightCard.css'

const EXCERPT_LINES = 3

/** The author and the day; the likes are the card's own, at the right of its bar. */
function metaOf(post: PostHighlight): string {
  return [post.author, dayOf(post.published)].filter((part) => part !== null).join(' · ')
}

interface HighlightCardProps {
  post: PostHighlight
  /** 1 for the most liked. */
  rank: number
}

/**
 * A highlight as a tile: the picture across the top, then its rank and title, the author and day, and the start of its text,
 * with the likes in its bar.
 * The list says the order, so the rank number is hidden from screen readers.
 */
export function HighlightCard({ post, rank }: HighlightCardProps) {
  const slug = readerSlug(post.slug)
  const { like, busy, press } = useLikeSwitch(slug, { count: post.likes, liked: null })
  const title = <><span className="highlight-card-rank" aria-hidden="true">{rank}</span>{post.title}</>
  return (
    <TileCard as="li" title={title} titleAs="h3" href={contentPath(PostType.POST, slug)} meta={metaOf(post)}
      likes={like.count} liked={like.liked === true} onLike={() => { if (!busy) void press() }}
      lines={EXCERPT_LINES}
      {...(post.thumbnail === null
        ? { media: <Icon className="highlight-card-none" icon={IconArticle} size="3em" /> }
        : { image: { src: post.thumbnail, alt: '' } })}>
      {post.excerpt}
    </TileCard>
  )
}
