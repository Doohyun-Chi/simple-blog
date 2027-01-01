import { useState } from 'react'
import type { IntegrationType } from './integration.ts'

/** The integrations the writer has connected in the editor; the dialog changes them, and a save sends them when they changed. */
export function useConnectedIntegrations(initial: IntegrationType[]) {
  const [connected, updateConnected] = useState<IntegrationType[]>(initial)
  return { connected, replace: (next: IntegrationType[]) => updateConnected([...next]) }
}
