import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthorKind } from '../model/Comment.ts'
import { ArchitectureTab, type DecisionIssue } from '../model/Decision.ts'
import { listOfDecisionIssues } from '../model/decisionApi.ts'
import { postBody } from '../model/postApi.ts'
import { ArchitecturePage } from './ArchitecturePage.tsx'

vi.mock('../model/postApi.ts', () => ({ postBody: vi.fn() }))
vi.mock('../model/decisionApi.ts', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../model/decisionApi.ts')>()),
  listOfDecisionIssues: vi.fn(),
}))

const readIssues = vi.mocked(listOfDecisionIssues)

function issueOf(id: number, authorKind: DecisionIssue['authorKind']): DecisionIssue {
  return {
    id, number: id, question: `question ${id}`, authorKind, author: null, agentName: authorKind === AuthorKind.AGENT ? 'agent' : null,
    createdDate: '2027-01-01T10:00:00', decisions: [], events: [], synced: null,
  }
}

function renderAdr() {
  return render(<ArchitecturePage slug="post" tab={ArchitectureTab.ADR} />)
}

beforeEach(() => {
  vi.mocked(postBody).mockResolvedValue({ title: 'T' } as unknown as Awaited<ReturnType<typeof postBody>>)
  readIssues.mockReset()
})

afterEach(() => {
  cleanup()
  document.title = 'Blog'
})

describe('ArchitecturePage title', () => {
  it('counts the questions that wait for the reader, and restores the old title on leaving', async () => {
    document.title = 'Blog'
    readIssues.mockResolvedValue({ issues: [issueOf(1, AuthorKind.AGENT)], lastEventId: 1 })
    const { unmount } = renderAdr()
    await waitFor(() => expect(document.title).toBe('(1) ADR · T'))
    unmount()
    expect(document.title).toBe('Blog')
  })

  it('shows no count when no question waits', async () => {
    readIssues.mockResolvedValue({ issues: [issueOf(2, AuthorKind.USER)], lastEventId: 2 })
    renderAdr()
    await waitFor(() => expect(document.title).toBe('ADR · T'))
  })
})

describe('ArchitecturePage expanded cards', () => {
  it('a card the reader opened stays open after a refresh', async () => {
    readIssues.mockResolvedValue({ issues: [issueOf(2, AuthorKind.USER)], lastEventId: 2 })
    renderAdr()
    const row = await screen.findByRole('button', { expanded: false, name: /question 2/ })
    fireEvent.click(row)
    expect(row.getAttribute('aria-expanded')).toBe('true')
    fireEvent.click(screen.getByRole('button', { name: '지금 새로고침' }))
    await waitFor(() => expect(readIssues).toHaveBeenCalledTimes(2))
    expect(document.getElementById('row-2')?.getAttribute('aria-expanded')).toBe('true')
  })
})
