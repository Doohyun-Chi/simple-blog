import { activeEditor$, onWindowChange$, useCellValues, usePublisher } from '@mdxeditor/editor'
import { useEffect } from 'react'

/**
 * Tells linkDialogPlugin when the window is resized or anything scrolls, the editor's own box included, so it measures the
 * link at the cursor again and the box under it follows the link. The plugin measures inside a read of the editor.
 */
export function useLinkBoxTracking() {
  const [activeEditor] = useCellValues(activeEditor$)
  const publishWindowChange = usePublisher(onWindowChange$)
  useEffect(() => {
    // Scroll events do not bubble, but they can be caught on the way down, whichever element scrolls.
    const update = () => activeEditor?.getEditorState().read(() => publishWindowChange(true))
    window.addEventListener('resize', update)
    document.addEventListener('scroll', update, { capture: true, passive: true })
    return () => {
      window.removeEventListener('resize', update)
      document.removeEventListener('scroll', update, { capture: true })
    }
  }, [activeEditor, publishWindowChange])
}
