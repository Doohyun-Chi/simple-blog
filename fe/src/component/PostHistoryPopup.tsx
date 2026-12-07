import { IconX } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { useEffect } from 'react'
import { type PostHistoryEntry, versionLabelOf } from '../model/PostHistory.ts'
import { usePostHistory } from '../model/usePostHistory.ts'
import './PostHistoryPopup.css'

interface PostHistoryPopupProps {
  slug: string
  /** The version the reader shows now, which the list marks; null while it is the post itself. */
  shown: number | null
  /** The version could not be read, which is said under the list. */
  failed: boolean
  onPick: (version: number) => void
  /** The close icon, or Esc. */
  onClose: () => void
}

/** Asks `onClose` when Esc is pressed, wherever the focus is: the popup is no modal, the page behind it stays in use. */
function useEscape(onClose: () => void) {
  useEffect(() => {
    const close = (event: KeyboardEvent) => event.key === 'Escape' && onClose()
    document.addEventListener('keydown', close)
    return () => document.removeEventListener('keydown', close)
  }, [onClose])
}

function VersionRow({ entry, shown, onPick }: { entry: PostHistoryEntry; shown: boolean; onPick: (version: number) => void }) {
  return (
    <li>
      <button type="button" className="post-history-row" aria-current={shown ? 'true' : undefined} onClick={() => onPick(entry.version)}>
        {versionLabelOf(entry)}
      </button>
    </li>
  )
}

/**
 * The list of the saved versions of a post under the history icon, per fe/DESIGN.md: version, date and time, the highest
 * first, with no header; a long list scrolls. Picking a row shows that version and leaves the popup open until it is closed.
 */
export function PostHistoryPopup({ slug, shown, failed, onPick, onClose }: PostHistoryPopupProps) {
  const history = usePostHistory(slug)
  useEscape(onClose)
  return (
    <div className="post-history-popup" role="dialog" aria-label="글 이력">
      <IconButton className="post-history-close" icon={IconX} label="글 이력 닫기" variant="ghost" size="sm" onClick={onClose} />
      {history.state === 'loading' && <Text variant="small" tone="tertiary">불러오는 중…</Text>}
      {history.state === 'failed' && <Text variant="small" tone="tertiary">이력을 불러오지 못했습니다.</Text>}
      {history.state === 'loaded' && history.value.versions.length === 0 && <Text variant="small" tone="tertiary">저장된 이력이 없습니다.</Text>}
      {history.state === 'loaded' && history.value.versions.length > 0 && (
        <ul className="post-history-list">
          {history.value.versions.map((entry) => <VersionRow key={entry.version} entry={entry} shown={entry.version === shown} onPick={onPick} />)}
        </ul>
      )}
      {failed && <Text variant="small" tone="tertiary">그 버전을 불러오지 못했습니다.</Text>}
    </div>
  )
}
