import { IconHeart, IconHeartFilled } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { HeartKind, heartOf, type LikePlacement } from '../model/PostLike.ts'
import { LikeProgress, type PostLikeControl } from '../model/usePostLike.ts'
import './LikeButton.css'

/** What a press that did not end in a new count says. */
const PROGRESS_NOTES: Partial<Record<LikeProgress, string>> = {
  [LikeProgress.PENDING]: '반영 중입니다. 잠시 후 다시 확인해 주세요.',
  [LikeProgress.FAILED]: '좋아요를 바꾸지 못했습니다.',
}

interface LikeButtonProps {
  /** The likes of the post and their switch, shared with the other like box of the page. */
  control: PostLikeControl
  /** Whether the visitor is signed in; a visitor who is not sees the count and a heart that says it needs a sign-in. */
  signedIn: boolean
  placement: LikePlacement
}

/** The heart of a signed-in visitor: red when they like the post, blue when only others do; pressing it switches. */
function Heart({ control }: { control: PostLikeControl }) {
  const liked = control.like?.liked ?? false
  const heart = heartOf(control.like)
  return (
    <IconButton className="like-button-heart" data-heart={heart} variant="ghost" size="sm"
      icon={heart === HeartKind.NONE ? IconHeart : IconHeartFilled} label={liked ? '좋아요 취소' : '좋아요'} aria-pressed={liked}
      disabled={control.like === null || control.progress === LikeProgress.BUSY} onClick={() => void control.toggle()} />
  )
}

/** The heart of a visitor who is not signed in: blue when anyone likes the post, and it says liking needs a sign-in. */
function SignedOutHeart({ control }: { control: PostLikeControl }) {
  const heart = heartOf(control.like)
  return (
    <IconButton className="like-button-heart like-button-heart-signed-out" data-heart={heart} variant="ghost" size="sm"
      icon={heart === HeartKind.NONE ? IconHeart : IconHeartFilled} label="로그인 후 좋아요를 누를 수 있습니다" disabled />
  )
}

/** A rounded box with the heart and the number of likes, and a note when a press did not end in a new count. */
export function LikeButton({ control, signedIn, placement }: LikeButtonProps) {
  const note = PROGRESS_NOTES[control.progress]
  return (
    <span className={`like-button like-button-${placement}`}>
      <span className="like-button-box">
        {signedIn ? <Heart control={control} /> : <SignedOutHeart control={control} />}
        <span className="like-button-count">{control.like?.count ?? 0}</span>
      </span>
      {note !== undefined && (
        <Text variant="small" tone={control.progress === LikeProgress.FAILED ? 'danger' : undefined} role="status">{note}</Text>
      )}
    </span>
  )
}
