import type { useEditConflict } from '../model/useEditConflict.ts'
import { ConflictDialog } from './ConflictDialog.tsx'
import { StaleNotice } from './StaleNotice.tsx'

interface EditConflictProps {
  conflict: ReturnType<typeof useEditConflict>
  /** The body as typed in the editor, which the dialog compares with the latest post's. */
  mine: string
}

/** What the editor shows about a post that changed elsewhere: the notice above it, and the dialog with the choices. */
export function EditConflict({ conflict, mine }: EditConflictProps) {
  const { latest, stale, merge } = conflict
  return (
    <>
      {stale !== null && <StaleNotice stale={stale} onReadLatest={() => void conflict.readLatest()} />}
      {latest !== null && <ConflictDialog latest={latest} mine={mine} merge={merge} onApply={conflict.apply} onClose={conflict.close} />}
    </>
  )
}
