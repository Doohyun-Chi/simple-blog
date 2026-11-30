import { IconHeart, IconHeartFilled } from '@tabler/icons-react'
import { HeartKind, heartOf } from '../model/PostLike.ts'
import './PostSummaryLikes.css'

/**
 * The likes of a post in the post list, in the colours of a post's like box: a red heart for the visitor's own like, a blue
 * one when only others like it, an empty one for none; then the count. Read as 좋아요 n개, and 내가 좋아요함 for the visitor's own.
 */
export function PostSummaryLikes({ likes, liked }: { likes: number; liked: boolean }) {
  const heart = heartOf({ count: likes, liked })
  const Icon = heart === HeartKind.NONE ? IconHeart : IconHeartFilled
  return (
    <span className="post-summary-likes" data-heart={heart} aria-label={liked ? `좋아요 ${likes}개, 내가 좋아요함` : `좋아요 ${likes}개`}>
      <Icon className="post-summary-likes-heart" size="1em" aria-hidden="true" />
      {likes}
    </span>
  )
}
