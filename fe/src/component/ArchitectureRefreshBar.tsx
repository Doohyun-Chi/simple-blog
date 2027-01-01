import { Select } from 'design-system'
import { IconButton } from 'design-system'
import { IconRefresh } from '@tabler/icons-react'
import { REFRESH_INTERVALS } from '../model/decisionRefresh.ts'
import { googleLoginUrl, returnPathOf } from '../model/identityApi.ts'
import { kstClockOf } from '../model/decisionRules.ts'
import './ArchitectureRefreshBar.css'

interface ArchitectureRefreshBarProps {
  checkedAt: Date | null
  failed: boolean
  signedOut: boolean
  intervalMs: number
  onChangeInterval: (intervalMs: number) => void
  onRefresh: () => void
}

/** What the refresh line says: the failure, or the clock of the last check. */
function statusTextOf(checkedAt: Date | null, failed: boolean): string {
  if (failed) {
    return '새로고침하지 못했습니다.'
  }
  return checkedAt === null ? '' : `${kstClockOf(checkedAt)} 확인`
}

/** The line at the end of the tabs: the last check, a manual refresh, and how often the screen refreshes by itself. */
export function ArchitectureRefreshBar({ checkedAt, failed, signedOut, intervalMs, onChangeInterval, onRefresh }: ArchitectureRefreshBarProps) {
  return (
    <div className="architecture-refresh">
      <span className="architecture-refresh-status" role="status">{statusTextOf(checkedAt, failed)}</span>
      {signedOut && (
        <a className="architecture-login" href={googleLoginUrl(returnPathOf(window.location))} target="_blank" rel="noopener noreferrer">
          새 탭에서 다시 로그인
        </a>
      )}
      <IconButton icon={IconRefresh} label="지금 새로고침" variant="ghost" size="sm" onClick={onRefresh} />
      <label className="architecture-refresh-interval">
        자동 새로고침
        <Select size="sm" value={String(intervalMs)} onChange={(event) => onChangeInterval(Number(event.target.value))}>
          {REFRESH_INTERVALS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
        </Select>
      </label>
    </div>
  )
}
