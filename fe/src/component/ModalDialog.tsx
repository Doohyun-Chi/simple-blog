import { type ReactNode, useEffect, useRef } from 'react'
import { createPortal } from 'react-dom'
import './ModalDialog.css'

interface ModalDialogProps {
  /** Names the dialog for assistive technology. */
  label: string
  /** Asked to close, by Esc. */
  onClose: () => void
  /** A wide dialog, for one that holds a large text area. */
  wide?: boolean
  children: ReactNode
}

/**
 * A native modal dialog that is open while it is mounted, so what it holds starts fresh each time. It sits above the page
 * and Esc asks `onClose`. It is rendered at the end of the body, so a dialog opened from within a form, such as the editor's,
 * never puts its own form inside that one: a nested form's submit never reaches the page's handlers.
 */
export function ModalDialog({ label, onClose, wide = false, children }: ModalDialogProps) {
  const dialog = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const element = dialog.current
    element?.showModal()
    return () => element?.close()
  }, [])

  return createPortal(
    <dialog
      ref={dialog}
      className={wide ? 'modal-dialog modal-dialog-wide' : 'modal-dialog'}
      aria-label={label}
      onCancel={(event) => {
        event.preventDefault()
        onClose()
      }}
    >
      {children}
    </dialog>,
    document.body,
  )
}
