import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from './apiClient.ts'
import { AuthorKind } from './Comment.ts'
import type { DecisionIssue } from './Decision.ts'
import { listOfDecisionIssues } from './decisionApi.ts'
import { BoardStatus } from './boardStatus.ts'
import { useDecisionIssues } from './useDecisionIssues.ts'

vi.mock('./decisionApi.ts', () => ({ listOfDecisionIssues: vi.fn() }))

const list = vi.mocked(listOfDecisionIssues)

function issueOf(id: number): DecisionIssue {
  return {
    id, number: id, question: 'q', authorKind: AuthorKind.AGENT, author: null, agentName: 'agent',
    createdDate: '2027-01-01T10:00:00', decisions: [], events: [], synced: null,
  }
}

const answerOf = (issues: DecisionIssue[], lastEventId = 1) => ({ issues, lastEventId })

const flush = () => act(() => vi.advanceTimersByTimeAsync(0))
const advance = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

beforeEach(() => {
  vi.useFakeTimers()
  list.mockReset()
  list.mockResolvedValue(answerOf([issueOf(1)]))
})

describe('useDecisionIssues reads', () => {
  it('reads the issues at once and shows them as ready', async () => {
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    expect(list).toHaveBeenCalledTimes(1)
    expect(list).toHaveBeenCalledWith('post', undefined)
    expect(result.current.status).toBe(BoardStatus.READY)
    expect(result.current.issues.map((issue) => issue.id)).toEqual([1])
  })

  it('asks again at the interval, from the event the last answer ended at', async () => {
    list.mockResolvedValueOnce(answerOf([issueOf(1)], 7))
    renderHook(() => useDecisionIssues('post', 1000))
    await flush()
    await advance(1000)
    expect(list).toHaveBeenCalledTimes(2)
    expect(list).toHaveBeenLastCalledWith('post', 7)
  })

  it('an interval of 0 turns the timer off', async () => {
    renderHook(() => useDecisionIssues('post', 0))
    await flush()
    await advance(60_000)
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('a re-render with the same slug and interval asks nothing again', async () => {
    const { rerender } = renderHook(({ slug }) => useDecisionIssues(slug, 0), { initialProps: { slug: 'post' } })
    await flush()
    rerender({ slug: 'post' })
    await flush()
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('a changed slug reads once more', async () => {
    const { rerender } = renderHook(({ slug }) => useDecisionIssues(slug, 0), { initialProps: { slug: 'post' } })
    await flush()
    rerender({ slug: 'other' })
    await flush()
    expect(list).toHaveBeenCalledTimes(2)
    expect(list).toHaveBeenLastCalledWith('other', expect.anything())
  })
})

describe('useDecisionIssues failures', () => {
  it('a lost session ends the board and stops the interval', async () => {
    list.mockRejectedValueOnce(new ApiError('unauthorized', 401))
    const { result } = renderHook(() => useDecisionIssues('post', 1000))
    await flush()
    expect(result.current.status).toBe(BoardStatus.SIGNED_OUT)
    await advance(10_000)
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('a refresh after the session expired reads again and shows ready', async () => {
    list.mockRejectedValueOnce(new ApiError('unauthorized', 401))
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    list.mockResolvedValueOnce(answerOf([issueOf(2)]))
    act(() => result.current.refresh())
    await flush()
    expect(result.current.status).toBe(BoardStatus.READY)
    expect(result.current.issues.map((issue) => issue.id)).toEqual([2])
  })

  it('a missing post ends the board', async () => {
    list.mockRejectedValueOnce(new ApiError('not found', 404))
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    expect(result.current.status).toBe(BoardStatus.NOT_FOUND)
  })

  it('another failure keeps the issues and marks the board failed', async () => {
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    list.mockRejectedValueOnce(new Error('network'))
    act(() => result.current.refresh())
    await flush()
    expect(result.current.failed).toBe(true)
    expect(result.current.issues.map((issue) => issue.id)).toEqual([1])
  })
})

describe('useDecisionIssues board actions', () => {
  it('merge puts an issue in without a read', async () => {
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    act(() => result.current.merge(issueOf(5)))
    expect(result.current.issues.map((issue) => issue.id)).toEqual([1, 5])
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('expire ends the board and stops its reads', async () => {
    const { result } = renderHook(() => useDecisionIssues('post', 1000))
    await flush()
    act(() => result.current.expire())
    expect(result.current.status).toBe(BoardStatus.SIGNED_OUT)
    await advance(10_000)
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('a merge after the session expired shows the board as ready again', async () => {
    const { result } = renderHook(() => useDecisionIssues('post', 0))
    await flush()
    act(() => result.current.expire())
    act(() => result.current.merge(issueOf(6)))
    expect(result.current.status).toBe(BoardStatus.READY)
  })
})
