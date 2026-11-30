import { cancelLinkEdit$, type EditLinkDialog, linkDialogState$, updateLink$, useCellValues, usePublisher } from '@mdxeditor/editor'
import { LinkEditForm } from './LinkEditForm.tsx'
import { ModalDialog } from './ModalDialog.tsx'

/**
 * The editor's link dialog, in place of the one linkDialogPlugin brings: it opens from the toolbar's link button or ⌘K
 * as a modal that links to a post of this blog or to a page elsewhere. A link in the body is edited by putting the cursor
 * in it and opening the dialog again; no popover shows over it.
 */
export function PostLinkDialog() {
  const [state] = useCellValues(linkDialogState$)
  // linkDialogPlugin types its LinkDialog as always rendering an element, hence the fragment rather than null.
  return state.type === 'edit' ? <LinkEditModal key={`${state.linkNodeKey}:${state.initialUrl}`} state={state} /> : <></>
}

function LinkEditModal({ state }: { state: EditLinkDialog }) {
  const updateLink = usePublisher(updateLink$)
  const cancel = usePublisher(cancelLinkEdit$)
  return (
    <ModalDialog label="링크" onClose={() => cancel()}>
      <LinkEditForm
        initialUrl={state.initialUrl}
        initialText={state.text}
        withText={state.withAnchorText}
        onSave={(url, text) => updateLink({ url, text, title: state.title })}
        onRemove={() => updateLink({ url: '', text: '', title: '' })}
        onCancel={() => cancel()}
      />
    </ModalDialog>
  )
}
