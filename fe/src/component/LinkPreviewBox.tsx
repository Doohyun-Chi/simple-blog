import {
  contentEditableWrapperElement$,
  editorRootElementRef$,
  type PreviewLinkDialog,
  removeLink$,
  switchFromPreviewToLinkEdit$,
  useCellValues,
  usePublisher,
} from '@mdxeditor/editor'
import { IconPencil, IconUnlink } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import type { CSSProperties } from 'react'
import { createPortal } from 'react-dom'
import { linkShowsInEditor } from '../model/linkBox.ts'
import { headingOfLink } from '../model/postLink.ts'
import { scrollEditorToEntry, useEditorToc } from '../model/useEditorToc.ts'
import { useLinkBoxTracking } from '../model/useLinkBoxTracking.ts'
import { entryOfHeading } from '../model/useTableOfContents.ts'
import './LinkPreviewBox.css'

/** The address of the link: opens in a new tab; for a link to a heading of the body it scrolls the editor to the heading. */
function LinkPreviewAddress({ preview }: { preview: PreviewLinkDialog }) {
  const entries = useEditorToc()
  const heading = headingOfLink(preview.url)
  if (heading === null) {
    return <a className="link-preview-url" href={preview.href ?? 'about:blank'} target="_blank" rel="noreferrer" title={preview.url}>{preview.url}</a>
  }
  const entry = entryOfHeading(entries, heading)
  return (
    <button type="button" className="link-preview-url" title={heading} disabled={entry === null}
      onClick={() => entry !== null && scrollEditorToEntry(entry)}>{heading}</button>
  )
}

/**
 * The small box under the link at the cursor, per fe/DESIGN.md: its address, which opens in a new tab so the post being
 * written stays open, then 편집 and 링크 해제. Pressing in the box keeps the cursor in the link, which both act on. Only
 * where it sits comes from the link; how it looks is in the stylesheet. It hides while the link is scrolled out of the text.
 */
export function LinkPreviewBox({ preview }: { preview: PreviewLinkDialog }) {
  const edit = usePublisher(switchFromPreviewToLinkEdit$)
  const removeLink = usePublisher(removeLink$)
  const [contentWrapper, editorRoot] = useCellValues(contentEditableWrapperElement$, editorRootElementRef$)
  useLinkBoxTracking()
  const { top, left, height } = preview.rectangle
  if (!linkShowsInEditor(preview.rectangle, contentWrapper, editorRoot?.current ?? null)) {
    return null
  }
  const place = { '--link-box-top': `${top + height}px`, '--link-box-left': `${left}px` } as CSSProperties
  return createPortal(
    <div className="link-preview-box" style={place} onPointerDown={(event) => event.preventDefault()}>
      <LinkPreviewAddress preview={preview} />
      <IconButton icon={IconPencil} label="링크 편집" variant="ghost" size="sm" onClick={() => edit()} />
      <IconButton icon={IconUnlink} label="링크 해제" variant="ghost" size="sm" onClick={() => removeLink()} />
    </div>,
    document.body,
  )
}
