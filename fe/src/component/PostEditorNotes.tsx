import type { ReactNode } from 'react'
import { cleanSlug } from 'design-system'
import type { PostType } from '../model/Post.ts'
import { googleLoginUrl } from '../model/identityApi.ts'
import { contentPath, editPath } from '../model/routePath.ts'
import type { TemplateSummary } from '../model/Template.ts'
import type { RemoveFailure } from '../model/usePostDraft.ts'
import type { SaveFailure, SaveState } from '../model/useSavePost.ts'

const REMOVE_FAILURE_TEXT: Record<RemoveFailure, string> = {
  forbidden: '작성자만 글을 삭제할 수 있습니다.',
  failed: '삭제하지 못했습니다. 로그인 상태를 확인하고 잠시 후 다시 시도해 주세요.',
}

const SAVE_FAILURE_TEXT: Record<SaveFailure, string> = {
  invalid: '제목, Slug, 해시태그를 확인해 주세요.',
  duplicate: '이미 사용 중인 Slug입니다.',
  status: '이 상태로는 저장하지 않았습니다. 여러 써클의 글은 초안으로 되돌릴 수 없고, '
    + '써클에 게시하려면 그 써클의 게시 권한이 필요합니다.',
  publishForbidden: '이 써클에 게시할 권한이 없습니다. Captain에게 게시 권한을 요청하세요.',
  conflict: '다른 곳에서 글이 수정되어 저장하지 않았습니다.',
  expired: '로그인이 만료되어 저장하지 못했습니다.',
  forbidden: '저장할 권한이 없습니다.',
  missing: '저장된 글을 찾을 수 없습니다. 다시 저장하면 새 글로 저장합니다.',
  circleMissing: '이 써클을 찾을 수 없거나 더 이상 멤버가 아닙니다. 써클을 바꾼 뒤 다시 저장해 주세요.',
  failed: '저장하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

/** The line under a field. */
export function FieldHint({ note }: { note: ReactNode }) {
  return (
    <div className="post-editor-hint">
      <span className="post-editor-note" role="status">{note}</span>
    </div>
  )
}

function saveNote(state: SaveState, published: boolean, contentType: PostType): ReactNode {
  switch (state.status) {
    case 'idle':
      return null
    case 'saving':
      return '저장 중…'
    case 'saved':
      return <>{published ? '저장했습니다.' : '초안으로 저장했습니다.'} <a href={contentPath(contentType, state.slug)}>보기</a></>
    case 'failed':
      return SAVE_FAILURE_TEXT[state.failure]
  }
}

function refusedForSession(state: SaveState): boolean {
  return state.status === 'failed' && state.failure === 'expired'
}

/**
 * The session ended: why (a refused save, else the keep-alive found nobody signed in), then the way to sign in again in a new tab,
 * so the editor and everything written in it stay as they are.
 */
function SessionExpiredNote({ refused }: { refused: boolean }) {
  return (
    <>
      {refused ? SAVE_FAILURE_TEXT.expired : '로그인이 만료되었습니다.'}
      {' '}
      <a href={googleLoginUrl()} target="_blank" rel="noreferrer">새 탭에서 다시 로그인</a>
      한 뒤 저장해 주세요. 작성 중인 내용은 이 탭에 그대로 남아 있습니다.
    </>
  )
}

interface NoteState {
  save: SaveState
  unsaved: boolean
  published: boolean
  contentType: PostType
  sessionExpired: boolean
}

/**
 * The session ended, else the save in progress or failed, else a warning while changes are unsaved, else the last save.
 * A save refused for the ended session says nothing once the writer has signed in again.
 */
function noteOf({ save, unsaved, published, contentType, sessionExpired }: NoteState): ReactNode {
  if (sessionExpired && save.status !== 'saving') {
    return <SessionExpiredNote refused={refusedForSession(save)} />
  }
  const state: SaveState = refusedForSession(save) ? { status: 'idle' } : save
  const busyOrFailed = state.status === 'saving' || state.status === 'failed'
  return unsaved && !busyOrFailed ? '저장하지 않은 변경이 있습니다.' : saveNote(state, published, contentType)
}

interface TitleNoteProps {
  saveState: SaveState
  unsaved: boolean
  published: boolean
  contentType: PostType
  removeFailure: RemoveFailure | null
  sessionExpired: boolean
  /** The circle name and its 변경 control, after the status; outside the status element, so it is not read out with each save (#146). */
  circle: ReactNode
}

/** The line under the title: why the last removal failed, else how the session and saving stand. */
export function TitleNote({ removeFailure, saveState, circle, ...rest }: TitleNoteProps) {
  const note = removeFailure === null ? noteOf({ save: saveState, ...rest }) : REMOVE_FAILURE_TEXT[removeFailure]
  return (
    <div className="post-editor-hint">
      <span className="post-editor-note" role="status">{note}</span>
      {circle}
    </div>
  )
}

/** The line under the slug: the characters a new slug may have, and that a slug the post already has can stay as it is. */
export function SlugNote({ slug, savedSlug }: { slug: string; savedSlug: string }) {
  const rule = '영문 대소문자, 숫자와 - 만 사용할 수 있습니다.'
  return <FieldHint note={slug === savedSlug && cleanSlug(slug) !== slug ? `기존 slug는 그대로 저장됩니다. 바꾸려면 ${rule}` : rule} />
}

/** Tells the writer the template was made from this post, with a link to edit it; the post itself stays as it was. */
export function TemplateMadeNote({ template }: { template: TemplateSummary }) {
  const link = <a href={editPath(template.slug)}>템플릿 편집하기</a>
  return <FieldHint note={<>템플릿 &lsquo;{template.name}&rsquo;을 만들었습니다. {link}</>} />
}
