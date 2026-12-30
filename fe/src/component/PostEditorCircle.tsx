import { LINKED_STATUS_TEXT } from '../model/useCircleLink.ts'
import type { PostStatus } from '../model/Post.ts'
import { CirclePublishBox } from './CirclePublishBox.tsx'
import { FieldHint } from './PostEditorNotes.tsx'

interface PostEditorCircleProps {
  /** The id of the saved post; null for a new post, which is published to a circle after its first save. */
  postId: number | null
  status: PostStatus | null
  linked: boolean
  onPublished: () => void
}

/** The circle line under the title: the note that a linked post's status is locked, and the control that lists the post in a circle. */
export function PostEditorCircle({ postId, status, linked, onPublished }: PostEditorCircleProps) {
  if (postId === null) {
    return null
  }
  return (
    <>
      {linked && <FieldHint note={LINKED_STATUS_TEXT} />}
      <CirclePublishBox postId={postId} status={status} onPublished={onPublished} />
    </>
  )
}
