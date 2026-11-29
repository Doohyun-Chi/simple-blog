import { IconDeviceFloppy, IconTrash, IconWorldCheck, IconWorldUpload } from '@tabler/icons-react'
import { IconButton } from 'design-system'

interface PublishButtonProps {
  published: boolean
  canSave: boolean
  onPublish: () => void
  onUnpublish: () => void
}

/** 공개 until the post is published; then the published icon, whose click (공개 취소) takes the post back to draft. */
function PublishButton({ published, canSave, onPublish, onUnpublish }: PublishButtonProps) {
  return (
    <IconButton
      icon={published ? IconWorldCheck : IconWorldUpload}
      label={published ? '공개됨 (누르면 공개 취소)' : '공개'}
      variant="primary"
      disabled={!canSave}
      onClick={published ? onUnpublish : onPublish}
    />
  )
}

interface PostEditorActionsProps {
  canSave: boolean
  canRemove: boolean
  published: boolean
  onSave: () => void
  onPublish: () => void
  onUnpublish: () => void
  onRemove: () => void
}

/** The buttons beside the title: 저장, 공개 (or 공개 취소) and 삭제. Publishing is the main action, deleting cannot be undone. */
export function PostEditorActions({ canSave, canRemove, published, onSave, onPublish, onUnpublish, onRemove }: PostEditorActionsProps) {
  return (
    <>
      <IconButton icon={IconDeviceFloppy} label="저장" disabled={!canSave} onClick={onSave} />
      <PublishButton published={published} canSave={canSave} onPublish={onPublish} onUnpublish={onUnpublish} />
      <IconButton icon={IconTrash} label="삭제" variant="danger" disabled={!canRemove} onClick={onRemove} />
    </>
  )
}
