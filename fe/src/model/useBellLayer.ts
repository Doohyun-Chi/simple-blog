import { type Dispatch, type RefObject, type SetStateAction, useEffect, useMemo, useRef, useState, useSyncExternalStore } from 'react'
import { subscribeUnread, unreadSnapshot } from './unreadCountStore.ts'
import { useUnreadCountPolling } from './useUnreadCountPolling.ts'

/** What the bell shows and does: the unread state, whether the layer is open, and the bell's own element. */
export interface BellLayer {
  unread: ReturnType<typeof unreadSnapshot>
  loggedIn: boolean
  open: boolean
  wrapper: RefObject<HTMLSpanElement | null>
  toggle: () => void
  close: () => void
}

/** Whether focus was inside the open layer, kept in a ref that only this module writes through `set`. */
interface LayerFocus {
  set: (inside: boolean) => void
  isInside: () => boolean
}

function useLayerFocus(): LayerFocus {
  const inside = useRef(false)
  return useMemo(() => ({
    set: (value: boolean) => {
      inside.current = value
    },
    isInside: () => inside.current,
  }), [])
}

/** Focus goes to the bell's button, as Esc does. */
function focusBellButton(wrapper: RefObject<HTMLSpanElement | null>): void {
  wrapper.current?.querySelector<HTMLButtonElement>('button')?.focus()
}

/**
 * Focus that was inside the layer goes back to the icon when the login expires; an icon that kept the focus is left alone. The flag is
 * cleared on the commit that closed the layer, whatever closed it, so a normal close cannot leave it set for a later expiry. It is not
 * cleared in the listener's cleanup: React runs that before this effect, which would lose the focus of the expiry.
 */
function useFocusBackOnExpiry(wrapper: RefObject<HTMLSpanElement | null>, loggedIn: boolean, open: boolean, focus: LayerFocus): void {
  useEffect(() => {
    if (!loggedIn && focus.isInside()) {
      focusBellButton(wrapper)
    }
    if (!open) {
      focus.set(false)
    }
  })
}

/** An expired login closes the layer, whichever request found it out, so that it does not open again by itself after a new sign-in. */
function useCloseOnExpiry(open: boolean, loggedIn: boolean, setOpen: Dispatch<SetStateAction<boolean>>): void {
  if (open && !loggedIn) {
    setOpen(false)
  }
}

/** Adds the three listeners of an open layer, and returns the function that removes them. */
function listenWhileOpen(onPointerDown: (event: PointerEvent) => void, onKeyDown: (event: KeyboardEvent) => void,
  onFocusIn: (event: FocusEvent) => void): () => void {
  document.addEventListener('pointerdown', onPointerDown)
  document.addEventListener('keydown', onKeyDown)
  document.addEventListener('focusin', onFocusIn)
  return () => {
    document.removeEventListener('pointerdown', onPointerDown)
    document.removeEventListener('keydown', onKeyDown)
    document.removeEventListener('focusin', onFocusIn)
  }
}

/** A press outside the bell closes the layer. */
function closeOnOutsidePress(event: PointerEvent, wrapper: RefObject<HTMLSpanElement | null>,
  setOpen: Dispatch<SetStateAction<boolean>>): void {
  if (!wrapper.current?.contains(event.target as Node)) {
    setOpen(false)
  }
}

/** Esc closes the layer and focuses the icon. */
function closeOnEscape(event: KeyboardEvent, wrapper: RefObject<HTMLSpanElement | null>, setOpen: Dispatch<SetStateAction<boolean>>): void {
  if (event.key === 'Escape') {
    setOpen(false)
    focusBellButton(wrapper)
  }
}

/** Focus moved: it is inside the layer or not, and that is remembered for an expiry. */
function rememberFocus(event: FocusEvent, focus: LayerFocus): void {
  focus.set(event.target instanceof Element && event.target.closest('.notification-layer') !== null)
}

/** While the layer is open: a press outside closes it, Esc closes it and focuses the icon, and focus inside the layer is remembered. */
function useLayerDismissal(open: boolean, setOpen: Dispatch<SetStateAction<boolean>>, wrapper: RefObject<HTMLSpanElement | null>,
  focus: LayerFocus): void {
  useEffect(() => {
    if (!open) {
      return undefined
    }
    return listenWhileOpen(
      (event) => closeOnOutsidePress(event, wrapper, setOpen),
      (event) => closeOnEscape(event, wrapper, setOpen),
      (event) => rememberFocus(event, focus),
    )
  }, [open, setOpen, wrapper, focus])
}

/** The bell's state: the shared unread count, the layer's open state, and the signed-in state that closes it. */
export function useBellLayer(signedIn: boolean | null): BellLayer {
  const unread = useSyncExternalStore(subscribeUnread, unreadSnapshot)
  const [open, setOpen] = useState(false)
  const wrapper = useRef<HTMLSpanElement>(null)
  const focus = useLayerFocus()
  useUnreadCountPolling(signedIn === true)
  const loggedIn = signedIn === true && unread.status !== 'signedOut'

  useCloseOnExpiry(open, loggedIn, setOpen)
  useFocusBackOnExpiry(wrapper, loggedIn, open, focus)
  useLayerDismissal(open, setOpen, wrapper, focus)
  return {
    unread,
    loggedIn,
    open,
    wrapper,
    toggle: () => setOpen((value) => !value),
    close: () => setOpen(false),
  }
}
