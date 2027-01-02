import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Worklog, WorklogSummary } from './worklog.ts'
import { WorklogStatus } from './worklog.ts'
import { worklogOf } from './worklogApi.ts'
import { useWorklog } from './useWorklog.ts'

vi.mock('./worklogApi.ts', () => ({ worklogOf: vi.fn() }))

const read = vi.mocked(worklogOf)

function summaryOf(entryCount: number): WorklogSummary {
  return {
    id: 3, title: 'w', status: WorklogStatus.OPEN, createdDate: '2027-01-01T10:00:00', completedDate: null,
    completedChannel: null, completedBy: null, entryCount, totals: { totalSeconds: 0, workedSeconds: 0, stalledSeconds: 0 },
  }
}

/** Lets the read that was asked for finish, and its answer be applied. */
const settle = () => act(() => new Promise<void>((resolve) => setTimeout(resolve, 0)))

const worklogOfSummary = (summary: WorklogSummary): Worklog => ({ ...summary, entries: [], agents: [], gaps: [] })

beforeEach(() => {
  read.mockReset()
})

describe('useWorklog reads', () => {
  it('reads the timeline when it is enabled and shows it', async () => {
    read.mockResolvedValue(worklogOfSummary(summaryOf(0)))
    const { result } = renderHook(() => useWorklog('post', summaryOf(0), true, 1))
    await settle()
    expect(read).toHaveBeenCalledTimes(1)
    expect(result.current.worklog?.id).toBe(3)
  })

  it('a disabled timeline reads nothing', async () => {
    renderHook(() => useWorklog('post', summaryOf(0), false, 1))
    await settle()
    expect(read).not.toHaveBeenCalled()
  })

  it('a re-render with the same revision reads nothing again', async () => {
    read.mockResolvedValue(worklogOfSummary(summaryOf(0)))
    const { rerender } = renderHook(({ stamp }) => useWorklog('post', summaryOf(0), true, stamp), { initialProps: { stamp: 1 } })
    await settle()
    rerender({ stamp: 2 })
    await settle()
    expect(read).toHaveBeenCalledTimes(1)
  })

  // Pins what the code does today: a failed read is read once more at once, since the retry stamp changes with the failure.
  // The doc comment of useWorklog says the retry waits for the next list read; that mismatch is reported, not fixed here.
  it('a failed read is read once more at once, and a later list read adds no read', async () => {
    read.mockRejectedValueOnce(new Error('network'))
    read.mockResolvedValue(worklogOfSummary(summaryOf(0)))
    const { result, rerender } = renderHook(({ stamp }) => useWorklog('post', summaryOf(0), true, stamp), { initialProps: { stamp: 1 } })
    await settle()
    expect(read).toHaveBeenCalledTimes(2)
    expect(result.current.failed).toBe(false)
    rerender({ stamp: 2 })
    await settle()
    expect(read).toHaveBeenCalledTimes(2)
  })
})

describe('useWorklog apply', () => {
  it('a completion answer replaces the timeline', async () => {
    read.mockResolvedValue(worklogOfSummary(summaryOf(0)))
    const { result } = renderHook(() => useWorklog('post', summaryOf(0), true, 1))
    await settle()
    const completed = { ...worklogOfSummary(summaryOf(2)), status: WorklogStatus.COMPLETED }
    act(() => result.current.apply(completed))
    expect(result.current.worklog?.status).toBe(WorklogStatus.COMPLETED)
  })
})
