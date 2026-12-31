import { useState } from 'react'
import { Button, Checkbox, Field, SlugInput, Text } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import { CirclePostAction, CopyFailure, type CopyOutcome, copyPost, MoveFailure, movePost } from '../model/circlePostApi.ts'
import { POST_SLUG_MAX_LENGTH } from '../model/Post.ts'
import { ChoiceRow } from './ChoiceRow.tsx'
import { ModalDialog } from './ModalDialog.tsx'
import './CircleChoiceDialog.css'

const TITLE_TEXT: Record<CirclePostAction, string> = { move: '글을 옮길 써클', copy: '글을 복사할 써클' }
const SUBMIT_TEXT: Record<CirclePostAction, string> = { move: '이동', copy: '복사' }

const MOVE_FAILURE_TEXT: Record<MoveFailure, string> = {
  invalid: '써클과 댓글 옵션을 확인해 주세요.',
  forbidden: '이 써클에 글을 옮길 권한이 없습니다. Captain에게 게시 권한을 요청하세요.',
  missing: '써클을 찾을 수 없거나 더 이상 멤버가 아닙니다.',
  conflict: '글이 그 사이에 바뀌었습니다. 새로고침한 뒤 다시 시도해 주세요.',
  status: '이 상태의 글은 옮길 수 없습니다. 공개된 글은 먼저 초안으로 되돌려 주세요.',
  failed: '글을 옮기지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

const COPY_FAILURE_TEXT: Record<CopyFailure, string> = {
  invalid: 'Slug를 확인해 주세요. 영문, 숫자, -만 쓸 수 있습니다.',
  forbidden: '이 써클에 글을 복사할 권한이 없습니다. Captain에게 게시 권한을 요청하세요.',
  missing: '써클을 찾을 수 없거나 더 이상 멤버가 아닙니다.',
  taken: '이미 사용 중인 Slug이거나 이 써클에 이미 있는 글입니다.',
  failed: '글을 복사하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

/** The slug suggested for a copy: the post's slug, cut so that the suffix fits the slug's length limit. */
function copySlugOf(postSlug: string): string {
  const suffix = '-copy'
  return `${postSlug.slice(0, POST_SLUG_MAX_LENGTH - suffix.length)}${suffix}`
}

/** What a move leaves behind (architecture-for-circle, movePost): a post in a circle leaves its members, a draft in no circle does not. */
function moveNoteOf(comments: boolean, canTakeComments: boolean): string {
  if (!canTakeComments) {
    return '이동하면 이 글은 대상 써클의 초안이 됩니다.'
  }
  const warning = '이동하면 이 글은 지금 써클의 멤버에게 더 이상 보이지 않고 대상 써클의 초안이 됩니다.'
  if (comments) {
    return `${warning} 댓글도 포함하면 대상 써클의 멤버가 댓글과 작성자 이름을 보게 됩니다.`
  }
  return `${warning} 댓글을 빼면 그 댓글은 다시 보이지 않습니다.`
}

/** What the dialog says of the comments, and of what the action leaves behind (architecture-for-circle, movePost and createPostCopy). */
function noteOf(action: CirclePostAction, comments: boolean, canTakeComments: boolean): string {
  if (action === CirclePostAction.MOVE) {
    return moveNoteOf(comments, canTakeComments)
  }
  if (comments) {
    return '댓글도 포함하면 대상 써클의 멤버가 댓글과 작성자 이름을 보게 됩니다.'
  }
  const commentsLeft = canTakeComments ? ' 댓글은 복사하지 않습니다.' : ''
  return `복사본은 대상 써클의 초안입니다. 작성자가 게시하기 전에는 다른 멤버에게 보이지 않습니다.${commentsLeft}`
}

interface CirclePostDialogProps {
  action: CirclePostAction
  /** The saved slug of the post, which the move or copy is made from. */
  postSlug: string
  /** The circles the post may go to: the requester's publishing circles, without the one it is in. */
  circles: Circle[]
  /** The version the editor read when the dialog opened; a move is refused when it is stale. */
  version: number
  /** Whether the post is listed in a circle, so that its comments can go with it. */
  canTakeComments: boolean
  onMoved: () => void
  onCopied: (slug: string) => void
  onClose: () => void
}

/**
 * The popup that moves or copies a saved post, laid out like the circle popup: the circle rows, the new slug of a copy, the comments
 * choice, the note on what happens, then 취소 and 이동 or 복사. A failure stays in the popup, in words.
 */
export function CirclePostDialog(props: CirclePostDialogProps) {
  const { action, postSlug, circles, version, canTakeComments, onMoved, onCopied, onClose } = props
  const [picked, updatePicked] = useState<string | null>(null)
  const [comments, updateComments] = useState(false)
  const [copySlug, updateCopySlug] = useState(copySlugOf(postSlug))
  const [failure, updateFailure] = useState<string | null>(null)
  const [busy, updateBusy] = useState(false)
  const includeComments = canTakeComments && comments

  async function submitMove(circleSlug: string) {
    const outcome = await movePost(postSlug, { circleSlug, includeComments, version })
    if (outcome.moved) {
      onMoved()
    } else {
      updateFailure(MOVE_FAILURE_TEXT[outcome.failure])
    }
  }

  async function submitCopy(circleSlug: string) {
    const outcome: CopyOutcome = await copyPost(postSlug, { circleSlug, slug: copySlug, includeComments })
    if (outcome.copied) {
      onCopied(outcome.slug)
    } else {
      updateFailure(COPY_FAILURE_TEXT[outcome.failure])
    }
  }

  async function submit() {
    if (picked === null || busy) {
      return
    }
    updateBusy(true)
    updateFailure(null)
    await (action === CirclePostAction.MOVE ? submitMove(picked) : submitCopy(picked))
    updateBusy(false)
  }

  return (
    <ModalDialog label={TITLE_TEXT[action]} onClose={onClose}>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); void submit() }}>
        <Text variant="label">{TITLE_TEXT[action]}</Text>
        <div className="circle-choice-choices" role="radiogroup" aria-label="써클">
          {circles.map((circle) => (
            <ChoiceRow key={circle.slug} group="circle-post" value={circle.slug} checked={picked === circle.slug}
              onChoose={updatePicked} name={circle.name} />
          ))}
        </div>
        {action === CirclePostAction.COPY && (
          <Field label="Slug" hint="영문, 숫자, -만 쓸 수 있습니다. 복사한 글의 주소가 됩니다.">
            <SlugInput name="copy-slug" maxLength={POST_SLUG_MAX_LENGTH} value={copySlug} onValueChange={updateCopySlug} />
          </Field>
        )}
        {canTakeComments && (
          <Checkbox name="comments" label="댓글도 포함" checked={comments} onChange={(event) => updateComments(event.target.checked)} />
        )}
        <Text variant="small" tone="tertiary">{noteOf(action, includeComments, canTakeComments)}</Text>
        {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>취소</Button>
          <Button type="submit" variant="primary" disabled={picked === null || busy}>{SUBMIT_TEXT[action]}</Button>
        </div>
      </form>
    </ModalDialog>
  )
}
