import { Button, Text } from 'design-system'
import { type PostConflict, shownTimeOf, sourceLabelOf } from '../model/PostConflict.ts'
import { ModalDialog } from './ModalDialog.tsx'

interface ConflictDialogProps {
  latest: PostConflict
  /** 차이 보기: closes the dialog and shows the difference in the editor. */
  onShowDiff: () => void
  /** 최신 내용 받기: the editor takes the latest post and what was typed is dropped. */
  onTakeLatest: () => void
  /** 내 내용 따로 보관: copies what was typed, then takes the latest post. */
  onKeepMine: () => void
  /** 내 내용으로 덮어쓰기: saves what was typed over the latest post. */
  onOverwrite: () => void
  /** Esc: leaves the choice for later. */
  onLater: () => void
}

/**
 * The choices when the post was saved elsewhere since the editor read it: who saved it and when, and what to do. 최신 내용 받기
 * is the main action; overwriting is the most deliberate and asks once more.
 */
export function ConflictDialog({ latest, onShowDiff, onTakeLatest, onKeepMine, onOverwrite, onLater }: ConflictDialogProps) {
  return (
    <ModalDialog label="글이 다른 곳에서 수정되었습니다" onClose={onLater}>
      <div className="modal-dialog-form">
        <Text variant="heading">글이 다른 곳에서 수정되었습니다</Text>
        <Text>
          {sourceLabelOf(latest.modifiedSource)}에서 {shownTimeOf(latest.modified)}에 저장한 내용이 있습니다. 어떻게 할까요?
        </Text>
        <div className="modal-dialog-actions">
          <Button onClick={onShowDiff}>차이 보기</Button>
          <Button onClick={onKeepMine}>내 내용 따로 보관</Button>
          <Button variant="danger" onClick={onOverwrite}>내 내용으로 덮어쓰기</Button>
          <Button variant="primary" autoFocus onClick={onTakeLatest}>최신 내용 받기</Button>
        </div>
      </div>
    </ModalDialog>
  )
}
