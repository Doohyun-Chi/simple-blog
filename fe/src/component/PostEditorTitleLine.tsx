import { confirm } from 'design-system'
import type { ReactNode, RefObject } from 'react'
import { type EditRights, POST_TITLE_MAX_LENGTH, PostType } from '../model/Post.ts'
import type { PostDraft } from '../model/usePostDraft.ts'
import type { SaveState } from '../model/useSavePost.ts'
import type { useTemplateMaking } from '../model/useTemplateMaking.ts'
import { NewPostTemplates } from './NewPostTemplates.tsx'
import { PostEditorActions } from './PostEditorActions.tsx'
import { HintedField } from './PostEditorField.tsx'
import { TitleNote } from './PostEditorNotes.tsx'

/** Whether the editor offers 템플릿으로 만들기: for a post saved at least once; a new one offers 템플릿 선택 instead. */
function makesTemplate(contentType: PostType, exists: boolean): boolean {
  return contentType === PostType.POST && exists
}

const REMOVE_QUESTION = '이 글을 삭제할까요? 삭제한 글은 되돌릴 수 없습니다.'

const UNPUBLISH_QUESTION = '공개를 취소하고 초안으로 되돌릴까요? 공유 링크와 피드에서 더 이상 보이지 않습니다.'

const CIRCLE_UNPUBLISH_QUESTION = '게시를 취소하고 초안으로 되돌릴까요? 써클 멤버에게 더 이상 보이지 않습니다.'

interface PostEditorTitleLineProps {
  draft: PostDraft
  saveState: SaveState
  contentType: PostType
  /** A new post, which starts with the focus in the title and offers the templates. */
  isNew: boolean
  initialTemplate?: string
  titleInput: RefObject<HTMLInputElement | null>
  focusTitle: () => void
  making: ReturnType<typeof useTemplateMaking>
  /** Whether a post listed in a circle, or one the visitor may not manage, keeps 공개 from changing its status. */
  publishLocked: boolean
  /** The rights of the visitor over the post: the title may change only with canManage, the post may be deleted only with canRemove. */
  rights: EditRights
  /** The circle name and its 변경 control, shown on the status line under the title. */
  circleNote: ReactNode
}

/** The title with the templates, and the save, publish, unpublish, remove and template buttons beside it. */
export function PostEditorTitleLine({ draft, saveState, contentType, isNew, initialTemplate, titleInput, focusTitle, making,
  publishLocked, rights, circleNote }: PostEditorTitleLineProps) {
  return (
    <div className="post-editor-title-line">
      <HintedField
        name="title"
        label="제목"
        autoFocus={isNew}
        disabled={!rights.canManage}
        inputRef={titleInput}
        placeholder={`제목 (최대 ${POST_TITLE_MAX_LENGTH}자)`}
        value={draft.title}
        onEdit={draft.editTitle}
        note={<TitleNote saveState={saveState} unsaved={draft.unsaved} published={draft.published} contentType={contentType}
          removeFailure={draft.removeFailure} sessionExpired={draft.sessionExpired} circle={circleNote} />}
      />
      {isNew && (
        <NewPostTemplates title={draft.title} slug={draft.slug} content={draft.content} saved={draft.exists} fill={draft.fill}
          onStarted={focusTitle} initialTemplate={initialTemplate} />
      )}
      <PostEditorActions
        canSave={draft.canSave}
        canRemove={draft.canRemove && rights.canRemove}
        publishLocked={publishLocked}
        published={draft.published}
        inCircle={draft.inCircle}
        onSave={() => void draft.save()}
        onPublish={() => void draft.publish()}
        onUnpublish={() => void draft.unpublish(() => confirm(draft.inCircle ? CIRCLE_UNPUBLISH_QUESTION : UNPUBLISH_QUESTION,
          { danger: true, okLabel: draft.inCircle ? '게시 취소' : '공개 취소' }))}
        onRemove={() => void draft.remove(() => confirm(REMOVE_QUESTION, { danger: true, okLabel: '삭제' }))}
        onMakeTemplate={makesTemplate(contentType, draft.exists) ? () => void making.start() : undefined}
        canMakeTemplate={draft.canSave}
      />
    </div>
  )
}
