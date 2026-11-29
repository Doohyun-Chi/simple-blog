import { IconHeart, IconHeartFilled } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { LikeProgress, usePostLike } from '../model/usePostLike.ts'
import './LikeButton.css'

/** What a press that did not end in a new count says. */
const PROGRESS_NOTES: Partial<Record<LikeProgress, string>> = {
  [LikeProgress.PENDING]: '반영 중입니다. 잠시 후 다시 확인해 주세요.',
  [LikeProgress.FAILED]: '좋아요를 바꾸지 못했습니다.',
}

interface LikeButtonProps {
  /** The slug of the post as readers see it. */
  slug: string
  /** Whether the visitor is signed in; a visitor who is not sees the count and a heart that says it needs a sign-in. */
  signedIn: boolean
}

/** The heart beside the bookmark star: the number of likes, filled when the visitor likes the post; pressing it switches. */
export function LikeButton({ slug, signedIn }: LikeButtonProps) {
  const { like, progress, toggle } = usePostLike(slug)
  const liked = like?.liked ?? false
  const note = PROGRESS_NOTES[progress]
  return (
    <span className="like-button">
      {signedIn
        ? <IconButton className="like-button-heart" data-liked={liked} variant="ghost" size="sm"
            icon={liked ? IconHeartFilled : IconHeart} label={liked ? '좋아요 취소' : '좋아요'} aria-pressed={liked}
            disabled={like === null || progress === LikeProgress.BUSY} onClick={() => void toggle()} />
        : <IconButton className="like-button-heart" variant="ghost" size="sm" icon={IconHeart}
            label="로그인 후 좋아요를 누를 수 있습니다" disabled />}
      {like !== null && <span className="like-button-count">{like.count}</span>}
      {note !== undefined && <Text variant="small" tone={progress === LikeProgress.FAILED ? 'danger' : undefined} role="status">{note}</Text>}
    </span>
  )
}
