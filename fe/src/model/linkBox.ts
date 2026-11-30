import { scrollContainerOf } from './listPosition.ts'

/** Where a link is on the screen, as linkDialogPlugin measures it. */
interface LinkRectangle {
  top: number
  height: number
}

/** The part of the screen the editor's text shows in: inside the box that scrolls it, below the toolbar that sticks on top. */
function visibleTextArea(contentWrapper: HTMLElement, editorRoot: HTMLElement | null): { top: number; bottom: number } {
  const scroller = scrollContainerOf(contentWrapper)
  const isPage = scroller === document.scrollingElement
  const box = isPage ? { top: 0, bottom: window.innerHeight } : scroller.getBoundingClientRect()
  const toolbar = editorRoot?.querySelector('.mdxeditor-toolbar')
  const toolbarBottom = toolbar?.getBoundingClientRect().bottom ?? box.top
  return { top: Math.max(box.top, toolbarBottom), bottom: box.bottom }
}

/**
 * Whether the link shows in the editor's text, so the box under it may show too. A link scrolled behind the toolbar or out
 * of the editor has no box, which would otherwise float over the title and the other fields.
 */
export function linkShowsInEditor(link: LinkRectangle, contentWrapper: HTMLElement | null, editorRoot: HTMLElement | null): boolean {
  if (contentWrapper === null) {
    return false
  }
  const area = visibleTextArea(contentWrapper, editorRoot)
  return link.top >= area.top && link.top + link.height <= area.bottom
}
