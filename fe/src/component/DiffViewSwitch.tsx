import { useEffect, useRef, useContext } from 'react'
import { usePublisher, viewMode$ } from '@mdxeditor/editor'
import { EditorDiffContext } from '../model/EditorDiff.ts'

/**
 * Switches the body editor to its diff mode each time the writer asks to see the difference from the latest post. It renders
 * nothing; it sits in the toolbar only to reach the editor's view mode, which has no handle outside it. The body of the latest
 * post is given to the editor with `diffSourcePlugin({ diffMarkdown })`.
 */
export function DiffViewSwitch() {
  const requests = useContext(EditorDiffContext)
  const changeViewMode = usePublisher(viewMode$)
  const handled = useRef(0)
  useEffect(() => {
    if (requests > handled.current) {
      changeViewMode('diff')
    }
    handled.current = requests
  }, [requests, changeViewMode])
  return null
}
