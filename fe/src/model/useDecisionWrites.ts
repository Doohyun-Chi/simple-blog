import { useCallback, useState } from 'react'
import type { DecisionIssue, DecisionRecord } from './Decision.ts'
import { DecisionStatus } from './Decision.ts'
import { addDecision, approveDecision, type DecisionWrite, raiseIssue, revokeDecision } from './decisionApi.ts'
import { conflictTextOf, FAILED_WRITE_TEXT, SIGNED_OUT_TEXT } from './decisionRules.ts'

/** The writes of the ADR screen. Each answers with what happened; a saved or refused write puts its issue into the board. */
export interface DecisionWrites {
  /** Approves a PENDING decision. Its outcome shows as a line on the issue. */
  approve: (issue: DecisionIssue, decision: DecisionRecord) => Promise<void>
  revoke: (issue: DecisionIssue, decision: DecisionRecord, replacement: string | null) => Promise<DecisionWrite>
  decide: (issue: DecisionIssue, content: string) => Promise<DecisionWrite>
  opine: (issue: DecisionIssue, content: string) => Promise<DecisionWrite>
  raise: (question: string) => Promise<DecisionWrite>
  /** Whether a write with this key is in flight. */
  busy: (key: string) => boolean
  /** The line an issue shows about its last approval, such as that another channel answered first; null for none. */
  noticeOf: (issueId: number) => string | null
}

/** The issue id of a write that raises a new question: no issue is handled by it. */
const NEW_ISSUE = -1

interface WriteOptions {
  slug: string
  merge: (issue: DecisionIssue) => void
  expire: () => void
  /** Called when a decision of this issue was saved by this reader: the issue then opens in the list when it leaves the answers. */
  handled: (issueId: number) => void
}

/** What an approval that did not go through says on its issue; a saved approval says nothing. */
function noticeOfWrite(write: DecisionWrite): string | null {
  if (write.state === 'conflict') {
    return conflictTextOf(write.issue)
  }
  if (write.state === 'signedOut') {
    return SIGNED_OUT_TEXT
  }
  return write.state === 'failed' ? FAILED_WRITE_TEXT : null
}

function withNotice(notices: Record<number, string>, issueId: number, text: string | null): Record<number, string> {
  const next = { ...notices }
  if (text === null) {
    delete next[issueId]
  } else {
    next[issueId] = text
  }
  return next
}

/** The writes of the ADR screen, with the busy keys and the notices of the issues. */
export function useDecisionWrites({ slug, merge, expire, handled }: WriteOptions): DecisionWrites {
  const [busyKeys, updateBusy] = useState<readonly string[]>([])
  const [notices, updateNotices] = useState<Record<number, string>>({})

  const run = useCallback(async (key: string, issueId: number, request: () => Promise<DecisionWrite>): Promise<DecisionWrite> => {
    updateBusy((keys) => [...keys, key])
    const write = await request()
    updateBusy((keys) => keys.filter((other) => other !== key))
    if (write.state === 'saved' || write.state === 'conflict') {
      merge(write.issue)
    }
    const savedHere = write.state === 'saved' && issueId !== NEW_ISSUE && key !== `opinion:${issueId}`
    const refusedApproval = write.state === 'conflict' && key.startsWith('approve:')
    if (savedHere || refusedApproval) {
      handled(issueId)
    }
    if (write.state === 'signedOut') {
      expire()
    }
    return write
  }, [merge, expire, handled])

  const approve = useCallback(async (issue: DecisionIssue, decision: DecisionRecord) => {
    const write = await run(`approve:${decision.id}`, issue.id, () => approveDecision(slug, issue.id, decision.id))
    updateNotices((prev) => withNotice(prev, issue.id, noticeOfWrite(write)))
  }, [run, slug])

  const revoke = useCallback((issue: DecisionIssue, decision: DecisionRecord, replacement: string | null) => run(
    `revoke:${decision.id}`,
    issue.id,
    () => revokeDecision(slug, issue.id, decision.id, decision.status, replacement),
  ), [run, slug])

  const decide = useCallback((issue: DecisionIssue, content: string) => run(
    `decide:${issue.id}`,
    issue.id,
    () => addDecision(slug, issue.id, DecisionStatus.DECIDED, content),
  ), [run, slug])

  const opine = useCallback((issue: DecisionIssue, content: string) => run(
    `opinion:${issue.id}`,
    issue.id,
    () => addDecision(slug, issue.id, DecisionStatus.OPINION, content),
  ), [run, slug])

  const raise = useCallback((question: string) => run('question', NEW_ISSUE, () => raiseIssue(slug, question)), [run, slug])

  return {
    approve,
    revoke,
    decide,
    opine,
    raise,
    busy: (key) => busyKeys.includes(key),
    noticeOf: (issueId) => notices[issueId] ?? null,
  }
}
