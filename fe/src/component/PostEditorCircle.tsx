import { type PostStatus, PostType } from '../model/Post.ts'
import { LINKED_STATUS_TEXT } from '../model/useCircleLink.ts'
import { CirclePublishBox } from './CirclePublishBox.tsx'
import { FieldHint } from './PostEditorNotes.tsx'

interface PostEditorCircleProps {
  /** Only a post is listed in a circle; a page or template shows nothing here. */
  contentType: PostType
  /** The id of the saved post; null for a new post, which is published to a circle after its first save. */
  postId: number | null
  status: PostStatus | null
  linked: boolean
  onPublished: () => void
}

/** The circle line under the title: the note that a linked post's status is locked, and the control that lists the post in a circle. */
export function PostEditorCircle({ contentType, postId, status, linked, onPublished }: PostEditorCircleProps) {
  if (postId === null || contentType !== PostType.POST) {
    return null
  }
  return (
    <>
      {linked && <FieldHint note={LINKED_STATUS_TEXT} />}
      <CirclePublishBox postId={postId} status={status} onPublished={onPublished} />
    </>
  )
}
