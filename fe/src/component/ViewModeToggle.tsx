import { IconEdit, IconMarkdown } from '@tabler/icons-react'
import { useCellValues, usePublisher, viewMode$ } from '@mdxeditor/editor'
import { IconButton, Text } from 'design-system'
import type { ReactNode } from 'react'
import './ViewModeToggle.css'

interface ViewModeToggleProps {
  /** The toolbar contents of the rich editor; they give way to a title while the Markdown source is shown. */
  children: ReactNode
}

/**
 * Toolbar contents that depend on the mode, and the one button that flips between the rich editor and the Markdown
 * source (from the diff against the latest post it goes back to the rich editor). Its icon, title and label show the mode it switches to, using Tabler icons. Needs the diffSourcePlugin.
 */
export function ViewModeToggle({ children }: ViewModeToggleProps) {
  const [viewMode] = useCellValues(viewMode$)
  const changeViewMode = usePublisher(viewMode$)
  const rich = viewMode === 'rich-text'
  const label = rich ? 'Markdown으로 보기' : '편집기로 보기'
  return (
    <>
      {rich ? children : <Text variant="small" tone="tertiary">{viewMode === 'diff' ? '최신 글과의 차이' : 'Markdown 소스'}</Text>}
      <IconButton className="view-mode-toggle" icon={rich ? IconMarkdown : IconEdit} label={label} size="sm"
        onClick={() => changeViewMode(rich ? 'source' : 'rich-text')} />
    </>
  )
}
