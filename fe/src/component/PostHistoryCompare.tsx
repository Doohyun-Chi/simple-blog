import { Button, Select } from 'design-system'
import { ConflictMode } from '../model/ConflictMode.ts'
import { useHistoryCompare } from '../model/useHistoryCompare.ts'
import type { usePostDraft } from '../model/usePostDraft.ts'
import type { PostVersionHandle } from '../model/usePostVersion.ts'
import { ConflictDialog } from './ConflictDialog.tsx'
import './PostHistoryCompare.css'

interface PostHistoryCompareProps {
  /** The slug the post is saved under. */
  slug: string
  draft: ReturnType<typeof usePostDraft>
  postVersion: PostVersionHandle
}

/**
 * Right of the slug: a combo box of the versions of the post, the one the editor holds first, and 비교, which compares the
 * version picked with what is in the editor in the dialog of a conflict, per fe/DESIGN.md.
 */
export function PostHistoryCompare({ slug, draft, postVersion }: PostHistoryCompareProps) {
  const compare = useHistoryCompare({ slug, draft, postVersion })
  return (
    <div className="post-history-compare">
      <Select name="history-version" aria-label="버전" value={String(compare.picked)} onFocus={compare.reload}
        onChange={(event) => compare.pick(Number(event.target.value))}>
        {compare.options.map((option) => <option key={option.version} value={String(option.version)}>{option.label}</option>)}
      </Select>
      <Button disabled={!compare.canCompare} onClick={() => void compare.open()}>비교</Button>
      {compare.past !== null && (
        <ConflictDialog latest={compare.past} mode={ConflictMode.HISTORY} mine={draft.content} merge={compare.merge}
          onApply={compare.apply} onClose={compare.close} />
      )}
    </div>
  )
}
