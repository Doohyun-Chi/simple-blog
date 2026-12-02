import { useState } from 'react'
import { type MergeSide, type MergeSides, type PostMerge } from './postMerge.ts'

/** What the writer does about a post saved elsewhere. */
export const ConflictChoice = { MERGE: 'merge', TAKE_LATEST: 'take-latest', KEEP_MINE: 'keep-mine', OVERWRITE: 'overwrite' } as const
export type ConflictChoice = (typeof ConflictChoice)[keyof typeof ConflictChoice]

/** The choice selected in the conflict dialog: merging when there is a merge to offer, else taking the latest post, which loses nothing of it. */
export function useConflictChoice(merge: PostMerge | null) {
  const [choice, choose] = useState<ConflictChoice>(merge === null ? ConflictChoice.TAKE_LATEST : ConflictChoice.MERGE)
  return { choice, choose }
}

/** The side chosen for each conflict of a merge; a conflict not chosen yet takes the latest post's. */
export function useMergeSides() {
  const [sides, updateSides] = useState<MergeSides>({})
  return { sides, chooseSide: (id: string, side: MergeSide) => updateSides((current) => ({ ...current, [id]: side })) }
}
