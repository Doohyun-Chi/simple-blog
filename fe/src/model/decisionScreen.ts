import { createContext, useContext } from 'react'
import type { DecisionDrafts } from './useDecisionDrafts.ts'
import type { DecisionWrites } from './useDecisionWrites.ts'

/** What the parts of the ADR screen share: the post, the clock for the waiting times, the open forms and the writes. */
export interface DecisionScreen {
  slug: string
  now: number
  drafts: DecisionDrafts
  writes: DecisionWrites
}

export const DecisionScreenContext = createContext<DecisionScreen | null>(null)

/** The screen of the part that asks for it; only the ADR screen shows these parts. */
export function useDecisionScreen(): DecisionScreen {
  const screen = useContext(DecisionScreenContext)
  if (screen === null) {
    throw new Error('A part of the decision screen is used outside of the ADR screen.')
  }
  return screen
}
