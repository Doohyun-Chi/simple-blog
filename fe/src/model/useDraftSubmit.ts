import { useState } from 'react'
import type { DecisionIssue } from './Decision.ts'
import type { DecisionWrite } from './decisionApi.ts'
import { basisOf, conflictTextOf, FAILED_WRITE_TEXT, SIGNED_OUT_TEXT, textProblemOf } from './decisionRules.ts'
import { useDecisionScreen } from './decisionScreen.ts'
import type { Draft } from './useDecisionDrafts.ts'

/** What a form asks for, and what sending it does. */
export interface DraftRules {
  maxLength: number
  /** Why an empty text cannot be sent, or null when an empty text is allowed. */
  emptyText: string | null
  /** Whether the form changes a decision: then a change made elsewhere meanwhile blocks sending the text. */
  decisionBound: boolean
  onSubmit: (text: string) => Promise<DecisionWrite>
}

/** The state of an open form: the line to show under its field, the conflict line, and the send. */
export interface DraftSubmit {
  error: string | null
  conflict: string | null
  sending: boolean
  submit: () => Promise<void>
  close: () => void
}

/** The send of an open form: validation after the first attempt, the reason a send failed, and the close once saved. */
export function useDraftSubmit(draftKey: string, draft: Draft, issue: DecisionIssue | null, rules: DraftRules): DraftSubmit {
  const { drafts } = useDecisionScreen()
  const [attempted, updateAttempted] = useState(false)
  const [sending, updateSending] = useState(false)
  const [failure, updateFailure] = useState<string | null>(null)
  // While a send is in flight the issue may already carry the reader's own change: that is no conflict.
  const changedElsewhere = rules.decisionBound && issue !== null && !sending && draft.basis !== basisOf(issue)
  const conflict = changedElsewhere && issue !== null ? conflictTextOf(issue) : null
  const problem = textProblemOf(draft.text, rules.maxLength, rules.emptyText)
  const close = () => drafts.setDraft(draftKey, null)

  const submit = async () => {
    updateAttempted(true)
    updateFailure(null)
    if (problem !== null || conflict !== null || sending) {
      return
    }
    updateSending(true)
    const write = await rules.onSubmit(draft.text)
    updateSending(false)
    if (write.state === 'saved') {
      close()
    } else if (write.state === 'failed') {
      updateFailure(FAILED_WRITE_TEXT)
    } else if (write.state === 'signedOut') {
      updateFailure(SIGNED_OUT_TEXT)
    }
  }

  return { error: failure ?? (attempted ? problem : null), conflict, sending, submit, close }
}
