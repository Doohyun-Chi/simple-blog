import { confirm } from 'design-system'
import type { useEditConflict } from '../model/useEditConflict.ts'
import { ConflictDialog } from './ConflictDialog.tsx'
import { StaleNotice } from './StaleNotice.tsx'

const OVERWRITE_QUESTION = '내 내용으로 덮어쓸까요? 다른 곳에서 저장한 최신 내용은 사라집니다.'

/** What the editor shows about a post that changed elsewhere: the notice above it, and the dialog with the choices. */
export function EditConflict({ conflict }: { conflict: ReturnType<typeof useEditConflict> }) {
  const { latest, notice } = conflict
  return (
    <>
      {notice !== null && (
        <StaleNotice notice={notice} stale={conflict.stale} onReadLatest={() => void conflict.readLatest()} onReopen={conflict.reopen} />
      )}
      {latest !== null && (
        <ConflictDialog
          latest={latest}
          onShowDiff={conflict.showDiff}
          onTakeLatest={conflict.takeLatest}
          onKeepMine={conflict.keepMine}
          onOverwrite={() => void conflict.overwrite(() => confirm(OVERWRITE_QUESTION, { danger: true, okLabel: '덮어쓰기' }))}
          onLater={conflict.later}
        />
      )}
    </>
  )
}
