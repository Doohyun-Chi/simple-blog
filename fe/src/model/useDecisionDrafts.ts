import { useCallback, useState } from 'react'

/** A form the reader has open: its text, and the state of the decision it was opened on (see basisOf). */
export interface Draft {
  text: string
  basis: string
}

/** The open forms of the ADR screen. They live here, not in the forms, so that a refresh never loses what was typed. */
export interface DecisionDrafts {
  draftOf: (key: string) => Draft | null
  /** Opens a form with this draft, or closes it with null. */
  setDraft: (key: string, draft: Draft | null) => void
  changeText: (key: string, text: string) => void
  /** Whether a form holds text, which the reader would lose by leaving the screen. */
  isDirty: boolean
}

function withDraft(drafts: Record<string, Draft>, key: string, draft: Draft | null): Record<string, Draft> {
  const next = { ...drafts }
  if (draft === null) {
    delete next[key]
  } else {
    next[key] = draft
  }
  return next
}

/** The drafts of the open forms, by key. */
export function useDecisionDrafts(): DecisionDrafts {
  const [drafts, updateDrafts] = useState<Record<string, Draft>>({})
  const setDraft = useCallback((key: string, draft: Draft | null) => {
    updateDrafts((prev) => withDraft(prev, key, draft))
  }, [])
  const changeText = useCallback((key: string, text: string) => {
    updateDrafts((prev) => {
      const current: Draft | undefined = prev[key]
      return current === undefined ? prev : withDraft(prev, key, { ...current, text })
    })
  }, [])
  const draftOf = (key: string): Draft | null => {
    const found: Draft | undefined = drafts[key]
    return found ?? null
  }
  const isDirty = Object.values(drafts).some((draft) => draft.text.trim() !== '')
  return { draftOf, setDraft, changeText, isDirty }
}
