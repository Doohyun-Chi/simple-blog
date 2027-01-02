import { describe, expect, it } from 'vitest'
import { AuthorKind } from './Comment.ts'
import { DECISION_STATUS_LABEL, DecisionStatus, type DecisionIssue, type DecisionRecord } from './Decision.ts'
import { AnswerKind, answerKindOf, answerListOf, rowStatusOf, waitingLabelOf } from './decisionRules.ts'

const MINUTE_MS = 60_000

function recordOf(status: DecisionStatus, createdDate: string): DecisionRecord {
  return {
    id: 1, content: 'decided', rationale: null, contextAnchor: null, contextVersion: null, status, authorKind: AuthorKind.USER,
    author: 'nick', agentName: null, createdDate,
  }
}

function issueOf(id: number, overrides: Partial<DecisionIssue>): DecisionIssue {
  return {
    id, number: id, question: 'q', authorKind: AuthorKind.AGENT, author: null, agentName: 'agent',
    createdDate: '2027-01-01T10:00:00', decisions: [], events: [], synced: null, ...overrides,
  }
}

describe('answerKindOf', () => {
  it('an agent question with no decision is a question to answer', () => {
    expect(answerKindOf(issueOf(1, {}))).toBe(AnswerKind.QUESTION)
  })

  it('a pending decision is an approval to answer', () => {
    const issue = issueOf(1, { decisions: [recordOf(DecisionStatus.PENDING, '2027-01-01T11:00:00')] })
    expect(answerKindOf(issue)).toBe(AnswerKind.APPROVAL)
  })

  it('a decided issue waits for nobody', () => {
    const issue = issueOf(1, { decisions: [recordOf(DecisionStatus.DECIDED, '2027-01-01T11:00:00')] })
    expect(answerKindOf(issue)).toBeNull()
  })
})

describe('answerListOf', () => {
  it('lists approvals before questions, each in the order it has waited', () => {
    const question = issueOf(1, { createdDate: '2027-01-01T09:00:00' })
    const olderApproval = issueOf(2, {
      authorKind: AuthorKind.USER,
      createdDate: '2027-01-01T08:00:00',
      decisions: [recordOf(DecisionStatus.PENDING, '2027-01-01T08:30:00')],
    })
    const newerApproval = issueOf(3, {
      authorKind: AuthorKind.USER,
      decisions: [recordOf(DecisionStatus.PENDING, '2027-01-01T10:30:00')],
    })
    expect(answerListOf([question, newerApproval, olderApproval]).map((issue) => issue.id)).toEqual([2, 3, 1])
  })
})

describe('rowStatusOf', () => {
  it('shows the label and tone of the latest decision status', () => {
    const issue = issueOf(1, { decisions: [recordOf(DecisionStatus.APPLIED, '2027-01-01T11:00:00')] })
    expect(rowStatusOf(issue)).toEqual(DECISION_STATUS_LABEL[DecisionStatus.APPLIED])
  })

  it('an agent question with no decision shows a warning, which is the tone of a turn the person owes', () => {
    expect(rowStatusOf(issueOf(1, {}))?.tone).toBe('warning')
  })

  it('a person question with no decision shows nothing', () => {
    expect(rowStatusOf(issueOf(1, { authorKind: AuthorKind.USER }))).toBeNull()
  })
})

describe('waitingLabelOf', () => {
  const since = Date.parse('2027-01-01T10:00:00+09:00')

  it('under a minute reads differently from one minute', () => {
    expect(waitingLabelOf(since, since + MINUTE_MS - 1)).not.toBe(waitingLabelOf(since, since + MINUTE_MS))
  })

  it('12:00 and 12:59 read the same, and 13:00 reads differently', () => {
    const at = (minutes: number, seconds = 0) => waitingLabelOf(since, since + minutes * MINUTE_MS + seconds * 1000)
    expect(at(12)).toBe(at(12, 59))
    expect(at(13)).not.toBe(at(12, 59))
  })
})
