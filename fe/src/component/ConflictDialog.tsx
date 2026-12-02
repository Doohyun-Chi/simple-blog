import { Button, Text } from 'design-system'
import { conflictDiffHtml } from '../model/conflictDiff.ts'
import { type PostConflict, shownTimeOf, sourceLabelOf } from '../model/PostConflict.ts'
import { type ConflictItem, ConflictField, MergeSide, type MergeSides, type PostMerge } from '../model/postMerge.ts'
import { ConflictChoice, useConflictChoice, useMergeSides } from '../model/useConflictChoice.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './ConflictDialog.css'

const CHOICES: { value: ConflictChoice; label: string; hint: string }[] = [
  {
    value: ConflictChoice.MERGE,
    label: '자동 병합',
    hint: '서로 다른 곳을 고쳤으면 합칩니다. 같은 곳을 고쳤으면 아래에서 고릅니다. 저장은 직접 합니다.',
  },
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

const FIELD_LABEL: Record<ConflictField, string> = { title: '제목', hashTags: '해시태그', content: '본문' }

const SIDES: { side: MergeSide; label: string }[] = [
  { side: MergeSide.MINE, label: '내 내용' },
  { side: MergeSide.THEIRS, label: '최신 내용' },
]

/** The text of one side of a conflict; nothing there (the side removed those lines) is said so. */
function SideText({ title, lines }: { title: string; lines: string[] }) {
  return (
    <div className="conflict-item-version">
      <Text variant="small" tone="tertiary">{title}</Text>
      <pre className="conflict-item-text">{lines.length === 0 ? '(없음)' : lines.join('\n')}</pre>
    </div>
  )
}

interface ConflictItemViewProps {
  item: ConflictItem
  side: MergeSide
  onChoose: (id: string, side: MergeSide) => void
}

/** One place both sides changed differently: the two versions, and which one the merge takes. */
function ConflictItemView({ item, side, onChoose }: ConflictItemViewProps) {
  return (
    <fieldset className="conflict-item">
      <legend>{FIELD_LABEL[item.field]}</legend>
      <div className="conflict-item-versions">
        <SideText title="내 내용" lines={item.mine} />
        <SideText title="최신 내용" lines={item.theirs} />
      </div>
      <div className="conflict-item-sides" role="radiogroup" aria-label={`${FIELD_LABEL[item.field]} 선택`}>
        {SIDES.map((option) => (
          <label key={option.side}>
            <input type="radio" name={`side-${item.id}`} value={option.side} checked={side === option.side}
              onChange={() => onChoose(item.id, option.side)} />
            {option.label}
          </label>
        ))}
      </div>
    </fieldset>
  )
}

interface MergeConflictsProps {
  merge: PostMerge
  sides: MergeSides
  onChoose: (id: string, side: MergeSide) => void
}

/** What the merge could not decide, one item per place; each takes the latest post's side unless the writer picks theirs. */
function MergeConflicts({ merge, sides, onChoose }: MergeConflictsProps) {
  if (merge.conflicts.length === 0) {
    return <Text variant="small" tone="tertiary">서로 겹치는 수정이 없어 그대로 합쳐집니다.</Text>
  }
  return (
    <div className="conflict-items">
      <Text variant="small" tone="tertiary">같은 곳을 서로 다르게 고쳤습니다. 어느 쪽을 쓸지 고르세요.</Text>
      {merge.conflicts.map((item) => <ConflictItemView key={item.id} item={item} side={sides[item.id] ?? MergeSide.THEIRS} onChoose={onChoose} />)}
    </div>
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
  /** The merge of what was typed with the latest post; null when the base the editor read is not known. */
  merge: PostMerge | null
  /** 적용: does what is chosen, with the side chosen for each conflict of the merge. */
  onApply: (choice: ConflictChoice, sides: MergeSides) => void
  /** 닫기, or Esc: leaves the post as it is. */
  onClose: () => void
}

/**
 * The choices when the post was saved elsewhere since the editor read it: who saved it and when, the difference, and what to
 * do, applied with 적용. Merging is chosen first when the base is known, else taking the latest post; choosing to overwrite and
 * applying it is the explicit choice.
 */
export function ConflictDialog({ latest, mine, merge, onApply, onClose }: ConflictDialogProps) {
  const { choice, choose } = useConflictChoice(merge)
  const { sides, chooseSide } = useMergeSides()
  return (
    <ModalDialog label="글이 다른 곳에서 수정되었습니다" onClose={onClose} wide>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); onApply(choice, sides) }}>
        <Text variant="heading">글이 다른 곳에서 수정되었습니다</Text>
        <Text>
          {sourceLabelOf(latest.modifiedSource)}에서 {shownTimeOf(latest.modified)}에 저장한 내용이 있습니다. 어떻게 할까요?
        </Text>
        <ConflictDiff latest={latest.content} mine={mine} />
        <div className="conflict-choices" role="radiogroup" aria-label="선택">
          {CHOICES.filter((item) => merge !== null || item.value !== ConflictChoice.MERGE)
            .map((item) => <Choice key={item.value} {...item} checked={choice === item.value} onChoose={choose} />)}
        </div>
        {merge !== null && choice === ConflictChoice.MERGE && <MergeConflicts merge={merge} sides={sides} onChoose={chooseSide} />}
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>닫기</Button>
          <Button type="submit" variant="primary">적용</Button>
        </div>
      </form>
    </ModalDialog>
  )
}
