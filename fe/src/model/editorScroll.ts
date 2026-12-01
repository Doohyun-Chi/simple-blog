/**
 * The element the rich editor scrolls its body in: mdxeditor-full-height makes it the scrolling box. The searchPlugin
 * scrolls the parent of the content instead, which never scrolls here, so its matches are scrolled to with this too.
 */
const EDITOR_SCROLLER = '.mdxeditor-root-contenteditable'

/** Scrolls the editor, and only the editor, so a box inside its body shows `margin` pixels below the top of the body. */
export function scrollEditorTo(inside: Element, box: DOMRect, margin = 0) {
  const scroller = inside.closest(EDITOR_SCROLLER)
  if (scroller === null) {
    return
  }
  const offset = box.top - scroller.getBoundingClientRect().top - margin
  scroller.scrollTo({ top: scroller.scrollTop + offset, behavior: 'smooth' })
}

/** Scrolls the editor to a range of its body, such as a match, when it is out of view, leaving it a third of the way down. */
export function revealInEditor(range: Range) {
  const inside = range.startContainer.parentElement
  const scroller = inside?.closest(EDITOR_SCROLLER) ?? null
  const box = range.getBoundingClientRect()
  if (inside === null || scroller === null) {
    return
  }
  const view = scroller.getBoundingClientRect()
  if (box.top < view.top || box.bottom > view.bottom) {
    scrollEditorTo(inside, box, view.height / 3)
  }
}
