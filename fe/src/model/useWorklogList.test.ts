import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from './apiClient.ts'
import { BoardStatus } from './useDecisionIssues.ts'
import { useWorklogList } from './useWorklogList.ts'
import type { WorklogSummary } from './worklog.ts'
import { WorklogStatus } from './worklog.ts'
import { listOfWorklogs } from './worklogApi.ts'

vi.mock('./worklogApi.ts', () => ({ listOfWorklogs: vi.fn() }))

const list = vi.mocked(listOfWorklogs)

function summaryOf(id: number): WorklogSummary {
  return {
    id, title: `w${id}`, status: WorklogStatus.OPEN, createdDate: '2027-01-01T10:00:00', completedDate: null,
    completedChannel: null, completedBy: null, entryCount: 0,
    totals: { totalSeconds: 0, workedSeconds: 0, stalledSeconds: 0 },
  }
}

const flush = () => act(() => vi.advanceTimersByTimeAsync(0))
const advance = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

beforeEach(() => {
  vi.useFakeTimers()
  list.mockReset()
  list.mockResolvedValue({ worklogs: [summaryOf(1)] })
})

describe('useWorklogList reads', () => {
  it('reads the list after one tick, and only while it is active', async () => {
    const { result } = renderHook(() => useWorklogList('post', 0, true))
    expect(list).not.toHaveBeenCalled()
    await flush()
    expect(list).toHaveBeenCalledTimes(1)
    expect(result.current.status).toBe(BoardStatus.READY)
    expect(result.current.worklogs.map((worklog) => worklog.id)).toEqual([1])
  })

  it('an inactive list reads nothing, even after a long time', async () => {
    renderHook(() => useWorklogList('post', 1000, false))
    await flush()
    await advance(60_000)
    expect(list).not.toHaveBeenCalled()
  })

  it('reads again at the interval', async () => {
    renderHook(() => useWorklogList('post', 1000, true))
    await flush()
    await advance(1000)
    expect(list).toHaveBeenCalledTimes(2)
  })

  it('a re-render with the same slug asks nothing again', async () => {
    const { rerender } = renderHook(({ slug }) => useWorklogList(slug, 0, true), { initialProps: { slug: 'post' } })
    await flush()
    rerender({ slug: 'post' })
    await flush()
    expect(list).toHaveBeenCalledTimes(1)
  })

  it('a changed slug reads once more', async () => {
    const { rerender } = renderHook(({ slug }) => useWorklogList(slug, 0, true), { initialProps: { slug: 'post' } })
    await flush()
    rerender({ slug: 'other' })
    await flush()
    expect(list).toHaveBeenCalledTimes(2)
    expect(list).toHaveBeenLastCalledWith('other')
  })
})

describe('useWorklogList failures', () => {
  it('a lost session ends the list; a refresh reads again', async () => {
    list.mockRejectedValueOnce(new ApiError('unauthorized', 401))
    const { result } = renderHook(() => useWorklogList('post', 1000, true))
    await flush()
    expect(result.current.status).toBe(BoardStatus.SIGNED_OUT)
    await advance(10_000)
    expect(list).toHaveBeenCalledTimes(1)
    list.mockResolvedValueOnce({ worklogs: [summaryOf(2)] })
    act(() => result.current.refresh())
    await flush()
    expect(result.current.status).toBe(BoardStatus.READY)
    expect(result.current.worklogs.map((worklog) => worklog.id)).toEqual([2])
  })

  it('a failed read keeps the list and marks it failed', async () => {
    const { result } = renderHook(() => useWorklogList('post', 0, true))
    await flush()
    list.mockRejectedValueOnce(new Error('network'))
    act(() => result.current.refresh())
    await flush()
    expect(result.current.failed).toBe(true)
    expect(result.current.worklogs.map((worklog) => worklog.id)).toEqual([1])
  })
})
