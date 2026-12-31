import { IconHeart, IconHeartFilled } from '@tabler/icons-react'
import { HeartKind, heartOf } from '../model/PostLike.ts'
import { useLikeSwitch } from '../model/useLikeSwitch.ts'
import './PostSummaryLikes.css'

interface PostSummaryLikesProps {
  /** The slug of the post as readers see it. */
  slug: string
  likes: number
  /** Whether the visitor likes the post; null where the list cannot say. */
  liked: boolean | null
  /** Whether the heart can be pressed; a draft shows its count only. */
  pressable?: boolean
}

/**
 * The likes of a post in the post list, in the colours of a post's like box: a red heart for the visitor's own like, a blue
 * one when only others like it, an empty one for none; then the count. Read as 좋아요 n개, and 내가 좋아요함 for the visitor's own.
 * The heart is a button that likes the post, or cancels the like, without opening the post; for a visitor who is not signed in
 * it asks them to sign in, and the like is done when they are back.
 */
export function PostSummaryLikes({ slug, likes, liked, pressable = true }: PostSummaryLikesProps) {
  return pressable ? <PressableLikes slug={slug} likes={likes} liked={liked} /> : <span className="post-summary-likes">좋아요 {likes}개</span>
}

function PressableLikes({ slug, likes, liked }: Omit<PostSummaryLikesProps, 'pressable'>) {
  const { like, busy, press } = useLikeSwitch(slug, { count: likes, liked })
  const own = like.liked === true
  const heart = heartOf({ count: like.count, liked: own })
  const Icon = heart === HeartKind.NONE ? IconHeart : IconHeartFilled
  return (
    <span className="post-summary-likes" data-heart={heart}>
      <button type="button" className="post-summary-likes-button" aria-pressed={own} disabled={busy}
        aria-label={own ? '좋아요 취소' : '좋아요'} onClick={(event) => { event.preventDefault(); event.stopPropagation(); void press() }}>
        <Icon className="post-summary-likes-heart" size="1em" aria-hidden="true" />
      </button>
      <span aria-label={own ? `좋아요 ${like.count}개, 내가 좋아요함` : `좋아요 ${like.count}개`}>{like.count}</span>
    </span>
  )
}
