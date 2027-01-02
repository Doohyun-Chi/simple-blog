import { useCallback, useState } from 'react'
import type { DecisionIssue, DecisionRecord } from './Decision.ts'
import { DecisionStatus } from './Decision.ts'
import { addDecision, approveDecision, type DecisionWrite, raiseIssue, revokeDecision } from './decisionApi.ts'
import { FAILED_WRITE_TEXT, SIGNED_OUT_TEXT } from './decisionRules.ts'
import type { HandoffMark } from './useAnswerHandoff.ts'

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

interface WriteOptions {
  slug: string
  merge: (issue: DecisionIssue) => void
  expire: () => void
  /**
   * Called with the issue a write was made on, as it was before the write, when this reader saved a change to it (`saved`) or had
   * an approval refused (`refused`): the issue then moves out of the answers, and a saved one is announced.
   */
  handled: (issue: DecisionIssue, mark: HandoffMark) => void
}

/** How a write of this reader handled its issue, or null when it did not change the answers. */
function handoffOf(write: DecisionWrite, key: string, issue: DecisionIssue | null): HandoffMark | null {
  if (issue === null) {
    return null
  }
  if (write.state === 'saved' && key !== `opinion:${issue.id}`) {
    return 'saved'
  }
  return write.state === 'conflict' && key.startsWith('approve:') ? 'refused' : null
}

/** What an approval that did not go through says on its issue; a saved or refused approval says nothing there. */
function noticeOfWrite(write: DecisionWrite): string | null {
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

  const run = useCallback(async (key: string, issue: DecisionIssue | null, request: () => Promise<DecisionWrite>): Promise<DecisionWrite> => {
    updateBusy((keys) => [...keys, key])
    const write = await request()
    updateBusy((keys) => keys.filter((other) => other !== key))
    if (write.state === 'saved' || write.state === 'conflict') {
      merge(write.issue)
    }
    const mark = handoffOf(write, key, issue)
    if (issue !== null && mark !== null) {
      handled(issue, mark)
    }
    if (write.state === 'signedOut') {
      expire()
    }
    return write
  }, [merge, expire, handled])

  const approve = useCallback(async (issue: DecisionIssue, decision: DecisionRecord) => {
    const write = await run(`approve:${decision.id}`, issue, () => approveDecision(slug, issue.id, decision.id))
    updateNotices((prev) => withNotice(prev, issue.id, noticeOfWrite(write)))
    return write
  }, [run, slug])

  const revoke = useCallback((issue: DecisionIssue, decision: DecisionRecord, replacement: string | null) => run(
    `revoke:${decision.id}`,
    issue,
    () => revokeDecision(slug, issue.id, decision.id, decision.status, replacement),
  ), [run, slug])

  const decide = useCallback((issue: DecisionIssue, content: string) => run(
    `decide:${issue.id}`,
    issue,
    () => addDecision(slug, issue.id, DecisionStatus.DECIDED, content),
  ), [run, slug])

  const opine = useCallback((issue: DecisionIssue, content: string) => run(
    `opinion:${issue.id}`,
    issue,
    () => addDecision(slug, issue.id, DecisionStatus.OPINION, content),
  ), [run, slug])

  const raise = useCallback((question: string) => run('question', null, () => raiseIssue(slug, question)), [run, slug])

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
