import { Button, Text } from 'design-system'
import { conflictDiffHtml } from '../model/conflictDiff.ts'
import { type PostConflict, shownTimeOf, sourceLabelOf } from '../model/PostConflict.ts'
import { ConflictChoice, useConflictChoice } from '../model/useConflictChoice.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './ConflictDialog.css'

const CHOICES: { value: ConflictChoice; label: string; hint: string }[] = [
  { value: ConflictChoice.TAKE_LATEST, label: '최신 내용 받기', hint: '편집기를 최신 내용으로 바꿉니다. 내가 쓴 내용은 사라집니다.' },
  { value: ConflictChoice.KEEP_MINE, label: '내 내용 따로 보관', hint: '내 본문을 클립보드에 복사하고, 편집기를 최신 내용으로 바꿉니다.' },
  { value: ConflictChoice.OVERWRITE, label: '내 내용으로 덮어쓰기', hint: '최신 내용 위에 내 내용을 저장합니다. 최신 내용은 사라집니다.' },
]

interface ChoiceProps {
  value: ConflictChoice
  label: string
  hint: string
  checked: boolean
  onChoose: (value: ConflictChoice) => void
}

/** One choice of the list: its label and what it does. */
function Choice({ value, label, hint, checked, onChoose }: ChoiceProps) {
  return (
    <label className={checked ? 'conflict-choice conflict-choice-checked' : 'conflict-choice'}>
      <input type="radio" name="conflict-choice" value={value} checked={checked} onChange={() => onChoose(value)} />
      <span className="conflict-choice-text">
        <span className="conflict-choice-name">{label}</span>
        <span className="conflict-choice-hint">{hint}</span>
      </span>
    </label>
  )
}

/** The rendered difference between the latest post and the writer's text, collapsed until it is opened, and scrolling. */
function ConflictDiff({ latest, mine }: { latest: string; mine: string }) {
  return (
    <details className="conflict-diff">
      <summary>차이 보기</summary>
      <Text variant="small" tone="tertiary">
        <del>최신 내용에만 있는 부분</del> · <ins>내 내용에만 있는 부분</ins>
      </Text>
      <div className="conflict-diff-body" dangerouslySetInnerHTML={{ __html: conflictDiffHtml(latest, mine) }} />
    </details>
  )
}

interface ConflictDialogProps {
  latest: PostConflict
  /** The body as typed in the editor. */
  mine: string
  /** 적용: does what is chosen. */
  onApply: (choice: ConflictChoice) => void
  /** 닫기, or Esc: leaves the post as it is. */
  onClose: () => void
}

/**
 * The choices when the post was saved elsewhere since the editor read it: who saved it and when, the difference, and what to
 * do, applied with 적용. Taking the latest post is chosen first; choosing to overwrite and applying it is the explicit choice.
 */
export function ConflictDialog({ latest, mine, onApply, onClose }: ConflictDialogProps) {
  const { choice, choose } = useConflictChoice()
  return (
    <ModalDialog label="글이 다른 곳에서 수정되었습니다" onClose={onClose} wide>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); onApply(choice) }}>
        <Text variant="heading">글이 다른 곳에서 수정되었습니다</Text>
        <Text>
          {sourceLabelOf(latest.modifiedSource)}에서 {shownTimeOf(latest.modified)}에 저장한 내용이 있습니다. 어떻게 할까요?
        </Text>
        <ConflictDiff latest={latest.content} mine={mine} />
        <div className="conflict-choices" role="radiogroup" aria-label="선택">
          {CHOICES.map((item) => <Choice key={item.value} {...item} checked={choice === item.value} onChoose={choose} />)}
        </div>
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>닫기</Button>
          <Button type="submit" variant="primary">적용</Button>
        </div>
      </form>
    </ModalDialog>
  )
}
