import { type PostConflict, shownTimeOf, sourceLabelOf } from './PostConflict.ts'
import { ConflictChoice } from './useConflictChoice.ts'

/** What the conflict dialog compares with the editor's text: the latest post (a save refused, or the editor idle), or a past version. */
export const ConflictMode = { CONFLICT: 'conflict', HISTORY: 'history' } as const
export type ConflictMode = (typeof ConflictMode)[keyof typeof ConflictMode]

/** One choice of the dialog: what it is called and what it does. */
export interface ChoiceWording {
  value: ConflictChoice
  label: string
  hint: string
}

/** The words of the dialog that depend on what it compares. */
export interface ConflictWording {
  heading: string
  /** Who saved the other text and when, and what the writer is asked. */
  intro: (other: PostConflict) => string
  /** The name of the writer's text and of the other one, in the choices of a merge and in the difference. */
  mine: string
  theirs: string
  /** The choices offered, in order; the merge is left out by the dialog when it cannot be made. */
  choices: ChoiceWording[]
}

const CONFLICT_WORDING: ConflictWording = {
  heading: '글이 다른 곳에서 수정되었습니다',
  intro: (latest) => `${sourceLabelOf(latest.modifiedSource)}에서 ${shownTimeOf(latest.modified)}에 저장한 내용이 있습니다. 어떻게 할까요?`,
  mine: '내 내용',
  theirs: '최신 내용',
  choices: [
    {
      value: ConflictChoice.MERGE,
      label: '자동 병합',
      hint: '서로 다른 곳을 고쳤으면 합칩니다. 같은 곳을 고쳤으면 아래에서 고릅니다. 저장은 직접 합니다.',
    },
    { value: ConflictChoice.TAKE_LATEST, label: '최신 내용 받기', hint: '편집기를 최신 내용으로 바꿉니다. 내가 쓴 내용은 사라집니다.' },
    { value: ConflictChoice.KEEP_MINE, label: '내 내용 따로 보관', hint: '내 본문을 클립보드에 복사하고, 편집기를 최신 내용으로 바꿉니다.' },
    { value: ConflictChoice.OVERWRITE, label: '내 내용으로 덮어쓰기', hint: '최신 내용 위에 내 내용을 저장합니다. 최신 내용은 사라집니다.' },
  ],
}

/** There is nothing to overwrite when comparing with a past version: the editor keeps its version, and what it holds is saved on top of it. */
const HISTORY_WORDING: ConflictWording = {
  heading: '선택한 버전과 비교',
  intro: (past) => `v${past.version}(${shownTimeOf(past.modified)}에 저장)과 편집 중인 내용을 비교합니다. 어떻게 할까요?`,
  mine: '편집 중인 내용',
  theirs: '선택한 버전',
  choices: [
    {
      value: ConflictChoice.MERGE,
      label: '자동 병합',
      hint: '서로 다른 곳을 고쳤으면 합칩니다. 같은 곳을 고쳤으면 아래에서 고릅니다. 저장은 직접 하며, 저장하면 새 버전이 됩니다.',
    },
    { value: ConflictChoice.TAKE_LATEST, label: '선택한 버전 받기', hint: '편집기를 선택한 버전으로 바꿉니다. 편집 중인 내용은 사라집니다.' },
    { value: ConflictChoice.KEEP_MINE, label: '편집 중인 내용 따로 보관', hint: '편집 중인 본문을 클립보드에 복사하고, 편집기를 선택한 버전으로 바꿉니다.' },
  ],
}

/** The words of each mode; the type makes every mode have its own. */
export const CONFLICT_WORDINGS: Record<ConflictMode, ConflictWording> = {
  [ConflictMode.CONFLICT]: CONFLICT_WORDING,
  [ConflictMode.HISTORY]: HISTORY_WORDING,
}
