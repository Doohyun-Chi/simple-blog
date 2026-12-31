import type { CoeditSetting } from '../model/circlePostApi.ts'
import { PostType } from '../model/Post.ts'
import { type CircleLinkState, LINKED_STATUS_TEXT } from '../model/useCircleLink.ts'
import { CirclePublishBox } from './CirclePublishBox.tsx'
import { CoeditToggle } from './CoeditToggle.tsx'
import { FieldHint } from './PostEditorNotes.tsx'

interface PostEditorCircleProps {
  /** Only a post is listed in a circle; a page or template shows nothing here. */
  contentType: PostType
  /** The circle state: the saved post's id is null until the first save, which then makes the publish control appear. */
  link: CircleLinkState
  /** The co-editing setting of a post linked to exactly one circle; absent otherwise, and then no toggle shows. */
  coedit?: CoeditSetting
}

/** The circle line under the title: the note that a linked post's status is locked, and the control that lists the post in a circle. */
export function PostEditorCircle({ contentType, link, coedit }: PostEditorCircleProps) {
  if (link.postId === null || contentType !== PostType.POST) {
    return null
  }
  return (
    <>
      {link.linked && <FieldHint note={LINKED_STATUS_TEXT} />}
      <CirclePublishBox postId={link.postId} status={link.status} linkedSlug={link.linkedSlug} defaultSlug={link.defaultSlug}
        onPublished={link.markLinked} />
      {/* A post published to a circle here shows the toggle only after a reload: coedit comes from the loaded post. */}
      {coedit?.isAuthor && <CoeditToggle circleSlug={coedit.circleSlug} postId={link.postId} initial={coedit.allowCoedit} />}
    </>
  )
}
