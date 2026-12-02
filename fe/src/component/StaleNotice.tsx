import { Button, Text } from 'design-system'
import { type PostVersion, shownTimeOf, sourceLabelOf } from '../model/PostConflict.ts'
import './StaleNotice.css'

interface StaleNoticeProps {
  /** What the idle check found, for the time and source it names. */
  stale: PostVersion
  /** 최신 내용 보기: reads the latest post and opens the choices. */
  onReadLatest: () => void
}

/**
 * The line above the editor that says the post changed elsewhere, instead of a dialog that would take the keys the writer is
 * typing. Saving is not blocked; the backend refuses an out of date save in any case.
 */
export function StaleNotice({ stale, onReadLatest }: StaleNoticeProps) {
  return (
    <div className="stale-notice" role="status">
      <Text variant="small">{sourceLabelOf(stale.modifiedSource)}에서 이 글을 수정했습니다 ({shownTimeOf(stale.modified)}).</Text>
      <Button size="sm" onClick={onReadLatest}>최신 내용 보기</Button>
    </div>
  )
}
