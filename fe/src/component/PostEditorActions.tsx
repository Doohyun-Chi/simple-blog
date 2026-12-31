import { IconDeviceFloppy, IconTemplate, IconTrash, IconWorldCheck, IconWorldUpload } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { hintOf, Hotkeys } from '../model/hotkeys.ts'

interface PublishButtonProps {
  published: boolean
  canSave: boolean
  /** A post listed in a circle is private: its status cannot be changed until it is unlinked. */
  locked: boolean
  onPublish: () => void
  onUnpublish: () => void
}

/** 공개 until the post is published; then the published icon, whose click (공개 취소) takes the post back to draft. */
function PublishButton({ published, canSave, locked, onPublish, onUnpublish }: PublishButtonProps) {
  return (
    <IconButton
      icon={published ? IconWorldCheck : IconWorldUpload}
      label={published ? '공개됨 (누르면 공개 취소)' : '공개'}
      variant="primary"
      disabled={!canSave || locked}
      onClick={published ? onUnpublish : onPublish}
    />
  )
}

interface PostEditorActionsProps {
  canSave: boolean
  canRemove: boolean
  /** Whether the post is listed in a circle, which keeps 공개 from changing its status. */
  publishLocked: boolean
  published: boolean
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
 * The buttons beside the title: 저장, 공개 (or 공개 취소), 템플릿으로 만들기 for a post, and 삭제. Publishing is the main action,
 * deleting cannot be undone.
 */
export function PostEditorActions(props: PostEditorActionsProps) {
  const { canSave, canRemove, published, publishLocked, onSave, onPublish, onUnpublish, onRemove, onMakeTemplate, canMakeTemplate } = props
  return (
    <>
      <IconButton icon={IconDeviceFloppy} label="저장" title={hintOf('저장', Hotkeys.SAVE)} disabled={!canSave} onClick={onSave} />
      <PublishButton published={published} canSave={canSave} locked={publishLocked} onPublish={onPublish} onUnpublish={onUnpublish} />
      {onMakeTemplate !== undefined && (
        <IconButton icon={IconTemplate} label="템플릿으로 만들기" disabled={!canMakeTemplate} onClick={onMakeTemplate} />
      )}
      <IconButton icon={IconTrash} label="삭제" variant="danger" disabled={!canRemove} onClick={onRemove} />
    </>
  )
}
