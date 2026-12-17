import { useEffect, useRef } from 'react'

/**
 * A keyboard shortcut from fe/DESIGN.md. `command` is Cmd on a Mac and Ctrl elsewhere; otherwise it is Option on a Mac and Alt
 * elsewhere. `code` names the physical key: Option+letter types another character on a Mac, so `event.key` cannot tell them.
 */
export interface Hotkey {
  code: string
  command: boolean
}

export const Hotkeys = {
  SAVE: { code: 'KeyS', command: true },
  TOC: { code: 'KeyT', command: false },
  FULL_SCREEN: { code: 'KeyL', command: false },
  TOGGLE_VIEW: { code: 'KeyV', command: false },
} as const satisfies Record<string, Hotkey>

function onMac(): boolean {
  return /Mac|iPhone|iPad/.test(navigator.platform)
}

/** The modifier keys held, as Meta, Ctrl, Alt and Shift digits. A shortcut needs exactly its modifier and no other. */
function modifiersOf(event: KeyboardEvent): string {
  return [event.metaKey, event.ctrlKey, event.altKey, event.shiftKey].map(Number).join('')
}

/** The modifiers a shortcut needs: Cmd (Meta) or Ctrl for `command`, otherwise Option or Alt. */
function modifiersFor(hotkey: Hotkey, mac: boolean): string {
  if (!hotkey.command) {
    return '0010'
  }
  return mac ? '1000' : '0100'
}

/** Whether the key press is the shortcut with exactly its modifier held, and no other. */
export function isHotkey(event: KeyboardEvent, hotkey: Hotkey, mac: boolean = onMac()): boolean {
  return event.code === hotkey.code && modifiersOf(event) === modifiersFor(hotkey, mac)
}

/** The label of a button with its shortcut, as the tooltip shows it: `저장 (Cmd+S)`. */
export function hintOf(label: string, hotkey: Hotkey, mac: boolean = onMac()): string {
  const modifier = hotkey.command ? (mac ? 'Cmd' : 'Ctrl') : (mac ? 'Option' : 'Alt')
  return `${label} (${modifier}+${hotkey.code.replace('Key', '')})`
}

/**
 * Runs the action of a shortcut wherever the focus is. The key is always taken from the browser, so the page is not saved and
 * no character is typed; the action itself runs once, not for each repeat of a held key.
 */
export function useHotkeys(bindings: ReadonlyArray<readonly [Hotkey, () => void]>) {
  const latest = useRef(bindings)
  useEffect(() => {
    latest.current = bindings
  })
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      const binding = latest.current.find(([hotkey]) => isHotkey(event, hotkey))
      if (binding !== undefined) {
        event.preventDefault()
        if (!event.repeat) {
          binding[1]()
        }
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])
}
