import { IconHistory } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { useState } from 'react'
import { PostHistoryPopup } from './PostHistoryPopup.tsx'
import './PostHistoryButton.css'

interface PostHistoryButtonProps {
  slug: string
  /** The past version the reader shows, null while it is the post itself. */
  shown: number | null
  /** The version could not be read. */
  failed: boolean
  onShow: (version: number) => void
}

/** The history icon, right of the SLUG button; it opens and closes the popup of the saved versions, per fe/DESIGN.md. */
export function PostHistoryButton({ slug, shown, failed, onShow }: PostHistoryButtonProps) {
  const [open, updateOpen] = useState(false)
  return (
    <div className="post-history">
      <IconButton icon={IconHistory} label="글 이력" size="sm" aria-expanded={open} onClick={() => updateOpen(!open)} />
      {open && <PostHistoryPopup slug={slug} shown={shown} failed={failed} onPick={onShow} onClose={() => updateOpen(false)} />}
    </div>
  )
}
