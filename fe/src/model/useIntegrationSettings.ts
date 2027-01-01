import { useEffect, useRef, useState } from 'react'

/**
 * The dialog of the integration settings: whether it is open, and the focus going back to its button once it closes. The focus
 * is not moved when the editor opens, only after the dialog has been open.
 */
export function useIntegrationSettings() {
  const [open, updateOpen] = useState(false)
  const button = useRef<HTMLButtonElement>(null)
  const wasOpen = useRef(false)
  useEffect(() => {
    if (open) {
      wasOpen.current = true
    } else if (wasOpen.current) {
      button.current?.focus()
    }
  }, [open])
  return { open, buttonRef: button, show: () => updateOpen(true), hide: () => updateOpen(false) }
}
