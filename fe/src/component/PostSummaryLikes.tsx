import { IconHeart } from '@tabler/icons-react'
import './PostSummaryLikes.css'

/** The number of likes of a post in the post list: a small heart and the count, read as 좋아요 n개. */
export function PostSummaryLikes({ likes }: { likes: number }) {
  return (
    <span className="post-summary-likes" aria-label={`좋아요 ${likes}개`}>
      <IconHeart size="1em" aria-hidden="true" />
      {likes}
    </span>
  )
}
