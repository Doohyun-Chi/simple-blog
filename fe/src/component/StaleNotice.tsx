import { Button, Text } from 'design-system'
import { type PostVersion, shownTimeOf, sourceLabelOf } from '../model/PostConflict.ts'
import type { EditNotice } from '../model/useEditConflict.ts'
import './StaleNotice.css'

interface StaleNoticeProps {
  notice: EditNotice
  /** What the idle check found, for the time and source it names. */
  stale: PostVersion | null
  /** 최신 내용 보기: reads the latest post and opens the choices. */
  onReadLatest: () => void
  /** 선택하기: opens the choices again after 차이 보기 or closing them. */
  onReopen: () => void
}

function messageOf(notice: EditNotice, stale: PostVersion | null): string {
  if (notice === 'undecided' || stale === null) {
    return '최신 글과 다른 상태입니다. 차이를 확인한 뒤 어떻게 할지 선택하세요.'
  }
  return `${sourceLabelOf(stale.modifiedSource)}에서 이 글을 수정했습니다 (${shownTimeOf(stale.modified)}).`
}

/**
 * The line above the editor that says the post changed elsewhere, instead of a dialog that would take the keys the writer is
 * typing. Saving is not blocked; the backend refuses an out of date save in any case.
 */
export function StaleNotice({ notice, stale, onReadLatest, onReopen }: StaleNoticeProps) {
  return (
    <div className="stale-notice" role="status">
      <Text variant="small">{messageOf(notice, stale)}</Text>
      <Button size="sm" onClick={notice === 'stale' ? onReadLatest : onReopen}>{notice === 'stale' ? '최신 내용 보기' : '선택하기'}</Button>
    </div>
  )
}
