import { activeEditor$, cancelLinkEdit$, type EditLinkDialog, removeLink$, updateLink$, useCellValues, usePublisher } from '@mdxeditor/editor'
import { useEditorToc } from '../model/useEditorToc.ts'
import { useLinkEditing } from '../model/useLinkEditing.ts'
import { LinkEditForm } from './LinkEditForm.tsx'
import { LinkPreviewBox } from './LinkPreviewBox.tsx'
import { ModalDialog } from './ModalDialog.tsx'

/**
 * The editor's link dialog, in place of the one linkDialogPlugin brings: it opens from the toolbar's link button or ⌘K
 * as a modal that links to a post of this blog or to a page elsewhere. With the cursor in a link of the body, a small box
 * under it edits or removes it.
 */
export function PostLinkDialog() {
  const { editing, preview, stillEditing, close } = useLinkEditing()
  if (editing === null) {
    // linkDialogPlugin types its LinkDialog as always rendering an element, hence the fragment rather than null.
    return preview === null ? <></> : <LinkPreviewBox preview={preview} />
  }
  return <LinkEditModal key={`${editing.linkNodeKey}:${editing.initialUrl}`} state={editing} stillEditing={stillEditing} onDone={close} />
}

interface LinkEditModalProps {
  state: EditLinkDialog
  stillEditing: boolean
  onDone: () => void
}

/**
 * The link as the dialog edits it. Saving and removing act on the link at the cursor, which is where it was when the dialog
 * opened. The plugin's own cancel and remove-by-empty-URL work in its edit mode only, so once it has left that mode the
 * link is removed with removeLink$ and closing just gives the focus back to the editor.
 */
function LinkEditModal({ state, stillEditing, onDone }: LinkEditModalProps) {
  const [activeEditor] = useCellValues(activeEditor$)
  const updateLink = usePublisher(updateLink$)
  const removeLink = usePublisher(removeLink$)
  const cancelEdit = usePublisher(cancelLinkEdit$)
  const finish = (action: () => void) => () => {
    action()
    onDone()
  }
  const headings = useEditorToc()
  const cancel = finish(() => (stillEditing ? cancelEdit() : activeEditor?.focus()))
  return (
    <ModalDialog label="링크" onClose={cancel}>
      <LinkEditForm
        initialUrl={state.initialUrl}
        initialText={state.text}
        withText={state.withAnchorText}
        headings={headings}
        onSave={(url, text) => finish(() => updateLink({ url, text, title: state.title }))()}
        onRemove={finish(() => (stillEditing ? updateLink({ url: '', text: '', title: '' }) : removeLink()))}
        onCancel={cancel}
      />
    </ModalDialog>
  )
}
