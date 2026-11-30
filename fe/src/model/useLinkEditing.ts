import { type EditLinkDialog, linkDialogState$, useCellValues } from '@mdxeditor/editor'
import { useState } from 'react'

export interface LinkEditing {
  /** The link being edited while the dialog is open, else null. */
  editing: EditLinkDialog | null
  /** Whether linkDialogPlugin still has the dialog in edit mode, which its own cancel and remove require. */
  stillEditing: boolean
  close: () => void
}

/**
 * Keeps the link dialog open from the moment linkDialogPlugin asks to edit a link until it is saved or closed. The plugin
 * leaves edit mode by itself as soon as focus moves into a modal: it reads the cursor again and, finding it in a link,
 * switches to its preview, which this dialog does not show.
 */
export function useLinkEditing(): LinkEditing {
  const [state] = useCellValues(linkDialogState$)
  const [seen, updateSeen] = useState(state)
  const [editing, updateEditing] = useState<EditLinkDialog | null>(null)
  if (state !== seen) {
    updateSeen(state)
    if (state.type === 'edit') {
      updateEditing(state)
    }
  }
  return { editing, stillEditing: state.type === 'edit', close: () => updateEditing(null) }
}
