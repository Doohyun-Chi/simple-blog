import { useState } from 'react'

/** What the writer does about a post saved elsewhere. */
export const ConflictChoice = { TAKE_LATEST: 'take-latest', KEEP_MINE: 'keep-mine', OVERWRITE: 'overwrite' } as const
export type ConflictChoice = (typeof ConflictChoice)[keyof typeof ConflictChoice]

/** The choice selected in the conflict dialog; taking the latest post is selected first, as the one that loses nothing of it. */
export function useConflictChoice() {
  const [choice, choose] = useState<ConflictChoice>(ConflictChoice.TAKE_LATEST)
  return { choice, choose }
}
