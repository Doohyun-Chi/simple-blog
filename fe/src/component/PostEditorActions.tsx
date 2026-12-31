import { IconDeviceFloppy, IconTemplate, IconTrash, IconUsers, IconWorldCheck, IconWorldUpload } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { hintOf, Hotkeys } from '../model/hotkeys.ts'

interface PublishButtonProps {
  published: boolean
  canSave: boolean
  /** A post listed in several circles cannot change its status here. */
  locked: boolean
  /** A post in a circle publishes to its circle (users icon); a post in no circle to everyone (globe). */
  inCircle: boolean
  onPublish: () => void
  onUnpublish: () => void
}

/** The accent fill shows that the post is published; before that the button has the save button's default background (#146). */
function fillOf(published: boolean): 'primary' | undefined {
  return published ? 'primary' : undefined
}

/**
 * The one publish control: for a post in a circle 써클에 게시, then 게시 취소 once published there; otherwise 공개, then the
 * published icon, whose click (공개 취소) takes the post back to draft.
 */
function PublishButton({ published, canSave, locked, inCircle, onPublish, onUnpublish }: PublishButtonProps) {
  const disabled = !canSave || locked
  const onClick = published ? onUnpublish : onPublish
  if (inCircle) {
    return <IconButton icon={IconUsers} label={published ? '게시 취소' : '써클에 게시'} variant={fillOf(published)} disabled={disabled}
      onClick={onClick} />
  }
  return (
    <IconButton
      icon={published ? IconWorldCheck : IconWorldUpload}
      label={published ? '공개됨 (누르면 공개 취소)' : '공개'}
      variant={fillOf(published)}
      disabled={disabled}
      onClick={onClick}
    />
  )
}

interface PostEditorActionsProps {
  canSave: boolean
  canRemove: boolean
  /** Whether the post is listed in several circles, which keeps the publish control from changing its status. */
  publishLocked: boolean
  published: boolean
  inCircle: boolean
  onSave: () => void
  onPublish: () => void
  onUnpublish: () => void
  onRemove: () => void
  /** 템플릿으로 만들기; without it the button is not shown, as for a new post, a template or a page. */
  onMakeTemplate?: () => void
  /** Whether 템플릿으로 만들기 can be pressed. */
  canMakeTemplate: boolean
}

/**
 * The buttons beside the title: 저장, the publish control, 템플릿으로 만들기 for a post, and 삭제. Publishing is the main action,
 * deleting cannot be undone.
 */
export function PostEditorActions(props: PostEditorActionsProps) {
  const { canSave, canRemove, published, publishLocked, inCircle, onSave, onPublish, onUnpublish, onRemove, onMakeTemplate,
    canMakeTemplate } = props
  return (
    <>
      <IconButton icon={IconDeviceFloppy} label="저장" title={hintOf('저장', Hotkeys.SAVE)} disabled={!canSave} onClick={onSave} />
      <PublishButton published={published} canSave={canSave} locked={publishLocked} inCircle={inCircle} onPublish={onPublish}
        onUnpublish={onUnpublish} />
      {onMakeTemplate !== undefined && (
        <IconButton icon={IconTemplate} label="템플릿으로 만들기" disabled={!canMakeTemplate} onClick={onMakeTemplate} />
      )}
      <IconButton icon={IconTrash} label="삭제" variant="danger" disabled={!canRemove} onClick={onRemove} />
    </>
  )
}
