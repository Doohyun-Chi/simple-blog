import { useCallback } from 'react'
import type { DecisionIssue, DecisionRecord } from './Decision.ts'
import { DecisionStatus } from './Decision.ts'
import { addDecision, approveDecision, type DecisionWrite, type NewDecisionStatus, raiseIssue, revokeDecision } from './decisionApi.ts'
import { FAILED_WRITE_TEXT, SIGNED_OUT_TEXT } from './decisionRules.ts'
import { useWriteNotices } from './useWriteNotices.ts'
import { type WriteHandlers, useWriteRun } from './useWriteRun.ts'

/** The writes of the ADR screen. Each answers with what happened; a saved or refused write puts its issue into the board. */
export interface DecisionWrites {
  /** Approves a PENDING decision. A refused approval is an alert; a signed-out or failed one shows as a line on the issue. */
  approve: (issue: DecisionIssue, decision: DecisionRecord) => Promise<DecisionWrite>
  revoke: (issue: DecisionIssue, decision: DecisionRecord, replacement: string | null) => Promise<DecisionWrite>
  decide: (issue: DecisionIssue, content: string) => Promise<DecisionWrite>
  opine: (issue: DecisionIssue, content: string) => Promise<DecisionWrite>
  raise: (question: string) => Promise<DecisionWrite>
  /** Whether a write with this key is in flight. */
  busy: (key: string) => boolean
  /** The line an issue shows about its last approval that failed or needs a sign-in; null for none. A refused approval is an alert. */
  noticeOf: (issueId: number) => string | null
}

interface WriteOptions extends WriteHandlers {
  slug: string
}

/** What an approval that did not go through says on its issue; a saved or refused approval says nothing there. */
function noticeOfWrite(write: DecisionWrite): string | null {
  if (write.state === 'signedOut') {
    return SIGNED_OUT_TEXT
  }
  return write.state === 'failed' ? FAILED_WRITE_TEXT : null
}

type RunWrite = ReturnType<typeof useWriteRun>['run']

/** Approves a pending decision; what does not go through is kept as the line of its issue. */
function useApproveWrite(slug: string, run: RunWrite, setNotice: (issueId: number, notice: string | null) => void) {
  return useCallback(async (issue: DecisionIssue, decision: DecisionRecord) => {
    const write = await run(`approve:${decision.id}`, issue, () => approveDecision(slug, issue.id, decision.id))
    setNotice(issue.id, noticeOfWrite(write))
    return write
  }, [run, slug, setNotice])
}

/** Adds a decision or an opinion to an issue; its key is the prefix and the issue id. */
function useAddDecision(slug: string, run: RunWrite, status: NewDecisionStatus, keyPrefix: string) {
  return useCallback((issue: DecisionIssue, content: string) => run(
    `${keyPrefix}${issue.id}`,
    issue,
    () => addDecision(slug, issue.id, status, content),
  ), [run, slug, status, keyPrefix])
}

/** The writes that only send their request: revoke, decide and opine. */
function usePlainWrites(slug: string, run: RunWrite) {
  const revoke = useCallback((issue: DecisionIssue, decision: DecisionRecord, replacement: string | null) => run(
    `revoke:${decision.id}`,
    issue,
    () => revokeDecision(slug, issue.id, decision.id, decision.status, replacement),
  ), [run, slug])
  const decide = useAddDecision(slug, run, DecisionStatus.DECIDED, 'decide:')
  const opine = useAddDecision(slug, run, DecisionStatus.OPINION, 'opinion:')
  return { revoke, decide, opine }
}

/** The writes of the ADR screen, with the busy keys and the notices of the issues. */
export function useDecisionWrites({ slug, merge, expire, handled }: WriteOptions): DecisionWrites {
  const { run, busy } = useWriteRun({ merge, expire, handled })
  const { noticeOf, setNotice } = useWriteNotices()
  const approve = useApproveWrite(slug, run, setNotice)
  const { revoke, decide, opine } = usePlainWrites(slug, run)
  const raise = useCallback((question: string) => run('question', null, () => raiseIssue(slug, question)), [run, slug])
  return { approve, revoke, decide, opine, raise, busy, noticeOf }
}
