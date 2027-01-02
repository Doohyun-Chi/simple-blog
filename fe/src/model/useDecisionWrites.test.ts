import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthorKind } from './Comment.ts'
import { type DecisionIssue, type DecisionRecord, DecisionStatus } from './Decision.ts'
import { addDecision, approveDecision, type DecisionWrite, raiseIssue, revokeDecision } from './decisionApi.ts'
import { FAILED_WRITE_TEXT, SIGNED_OUT_TEXT } from './decisionRules.ts'
import { useDecisionWrites } from './useDecisionWrites.ts'

vi.mock('./decisionApi.ts', () => ({
  approveDecision: vi.fn(), revokeDecision: vi.fn(), addDecision: vi.fn(), raiseIssue: vi.fn(),
}))

const approve = vi.mocked(approveDecision)
const revoke = vi.mocked(revokeDecision)
const decide = vi.mocked(addDecision)
const raise = vi.mocked(raiseIssue)

function issueOf(id: number): DecisionIssue {
  return {
    id, number: id, question: 'q', authorKind: AuthorKind.AGENT, author: null, agentName: 'agent',
    createdDate: '2027-01-01T10:00:00', decisions: [], events: [], synced: null,
  }
}

function pendingOf(id: number): DecisionRecord {
  return {
    id, content: 'c', rationale: null, contextAnchor: null, contextVersion: null, status: DecisionStatus.PENDING,
    authorKind: AuthorKind.AGENT, author: null, agentName: 'agent', createdDate: '2027-01-01T10:00:00',
  }
}

const issue = issueOf(4)
const decision = pendingOf(9)

/** The handling of one write: what the board is told, what the handoff is told, and the notice of the issue. */
function setup() {
  const merge = vi.fn()
  const expire = vi.fn()
  const handled = vi.fn()
  const hook = renderHook(() => useDecisionWrites({ slug: 'post', merge, expire, handled }))
  return { merge, expire, handled, writes: hook.result }
}

const saved = (id: number): DecisionWrite => ({ state: 'saved', issue: issueOf(id) })
const conflict = (id: number): DecisionWrite => ({ state: 'conflict', issue: issueOf(id) })

beforeEach(() => {
  approve.mockReset()
  revoke.mockReset()
  decide.mockReset()
  raise.mockReset()
})

describe('approval', () => {
  it('a saved approval merges the issue and is handed off as saved, with no notice', async () => {
    approve.mockResolvedValue(saved(4))
    const { merge, handled, writes } = setup()
    await act(() => writes.current.approve(issue, decision))
    expect(merge).toHaveBeenCalledWith(expect.objectContaining({ id: 4 }))
    expect(handled).toHaveBeenCalledWith(issue, 'saved')
    expect(writes.current.noticeOf(4)).toBeNull()
  })

  it('a refused approval merges the issue and is handed off as refused, with no notice line', async () => {
    approve.mockResolvedValue(conflict(4))
    const { merge, handled, writes } = setup()
    await act(() => writes.current.approve(issue, decision))
    expect(merge).toHaveBeenCalledTimes(1)
    expect(handled).toHaveBeenCalledWith(issue, 'refused')
    expect(writes.current.noticeOf(4)).toBeNull()
  })

  it('an approval with an expired session ends the board and shows the sign-in line', async () => {
    approve.mockResolvedValue({ state: 'signedOut' })
    const { expire, handled, writes } = setup()
    await act(() => writes.current.approve(issue, decision))
    expect(expire).toHaveBeenCalledTimes(1)
    expect(handled).not.toHaveBeenCalled()
    expect(writes.current.noticeOf(4)).toBe(SIGNED_OUT_TEXT)
  })

  it('a failed approval shows the failure line and is not handed off', async () => {
    approve.mockResolvedValue({ state: 'failed' })
    const { handled, writes } = setup()
    await act(() => writes.current.approve(issue, decision))
    expect(handled).not.toHaveBeenCalled()
    expect(writes.current.noticeOf(4)).toBe(FAILED_WRITE_TEXT)
  })

  it('while an approval is on the way its key is busy, and not after', async () => {
    let finish: (write: DecisionWrite) => void = () => undefined
    approve.mockReturnValue(new Promise((resolve) => {
      finish = resolve
    }))
    const { writes } = setup()
    let pending: Promise<DecisionWrite> | undefined
    act(() => {
      pending = writes.current.approve(issue, decision)
    })
    expect(writes.current.busy('approve:9')).toBe(true)
    await act(async () => {
      finish(saved(4))
      await pending
    })
    expect(writes.current.busy('approve:9')).toBe(false)
  })
})

describe('other writes', () => {
  it('a refused revoke merges the issue but is not handed off', async () => {
    revoke.mockResolvedValue(conflict(4))
    const { merge, handled, writes } = setup()
    await act(() => writes.current.revoke(issue, decision, null))
    expect(merge).toHaveBeenCalledTimes(1)
    expect(handled).not.toHaveBeenCalled()
  })

  it('a saved decision is handed off as saved', async () => {
    decide.mockResolvedValue(saved(4))
    const { handled, writes } = setup()
    await act(() => writes.current.decide(issue, 'ok'))
    expect(handled).toHaveBeenCalledWith(issue, 'saved')
  })

  it('a saved opinion is not handed off', async () => {
    decide.mockResolvedValue(saved(4))
    const { handled, writes } = setup()
    await act(() => writes.current.opine(issue, 'hmm'))
    expect(handled).not.toHaveBeenCalled()
  })

  it('a saved question merges its issue and hands off nothing, since it has no issue to leave', async () => {
    raise.mockResolvedValue(saved(12))
    const { merge, handled, writes } = setup()
    await act(() => writes.current.raise('why'))
    expect(merge).toHaveBeenCalledWith(expect.objectContaining({ id: 12 }))
    expect(handled).not.toHaveBeenCalled()
  })
})

describe('useDecisionWrites identity', () => {
  it('keeps the write functions the same over a re-render', () => {
    const merge = vi.fn()
    const expire = vi.fn()
    const handled = vi.fn()
    const hook = renderHook(() => useDecisionWrites({ slug: 'post', merge, expire, handled }))
    const before = hook.result.current
    hook.rerender()
    const after = hook.result.current
    expect(after.approve).toBe(before.approve)
    expect(after.revoke).toBe(before.revoke)
    expect(after.decide).toBe(before.decide)
    expect(after.opine).toBe(before.opine)
    expect(after.raise).toBe(before.raise)
  })
})
