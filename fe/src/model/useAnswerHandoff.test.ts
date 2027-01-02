import { describe, expect, it, vi } from 'vitest'
import { renderHook } from '@testing-library/react'
import { type HandoffMark, type HandoffOptions, useAnswerHandoff } from './useAnswerHandoff.ts'

function optionsOf(cardIds: number[], openIds: number[], marks: Map<number, HandoffMark>, onHandedOff: () => void,
  updateExpanded: HandoffOptions['updateExpanded']): HandoffOptions {
  return { cardIds, openIds: new Set(openIds), handled: { current: marks }, updateExpanded, onHandedOff }
}

describe('useAnswerHandoff', () => {
  it('collapses a card that left the answer section and announces it when the reader saved it', () => {
    const onHandedOff = vi.fn()
    const updateExpanded = vi.fn()
    const marks = new Map<number, HandoffMark>([[3, 'saved']])
    const { rerender } = renderHook((props: HandoffOptions) => useAnswerHandoff(props), {
      initialProps: optionsOf([1, 2, 3], [3], marks, onHandedOff, updateExpanded),
    })
    rerender(optionsOf([1, 2], [], marks, onHandedOff, updateExpanded))
    expect(updateExpanded).toHaveBeenCalledTimes(1)
    expect(onHandedOff).toHaveBeenCalledTimes(1)
  })

  it('does not announce a card the reader refused', () => {
    const onHandedOff = vi.fn()
    const updateExpanded = vi.fn()
    const marks = new Map<number, HandoffMark>([[3, 'refused']])
    const { rerender } = renderHook((props: HandoffOptions) => useAnswerHandoff(props), {
      initialProps: optionsOf([1, 2, 3], [3], marks, onHandedOff, updateExpanded),
    })
    rerender(optionsOf([1, 2], [], marks, onHandedOff, updateExpanded))
    expect(onHandedOff).not.toHaveBeenCalled()
  })

  it('the card that left collapses, and focus moves to the next card', () => {
    const card = document.createElement('div')
    card.id = 'issue-2'
    document.body.appendChild(card)
    const focus = vi.spyOn(card, 'focus')
    const onHandedOff = vi.fn()
    const updateExpanded = vi.fn()
    const marks = new Map<number, HandoffMark>([[1, 'saved']])
    const { rerender } = renderHook((props: HandoffOptions) => useAnswerHandoff(props), {
      initialProps: optionsOf([1, 2, 3], [1], marks, onHandedOff, updateExpanded),
    })
    rerender(optionsOf([2, 3], [], marks, onHandedOff, updateExpanded))
    const collapse = updateExpanded.mock.calls[0][0] as (prev: ReadonlySet<number>) => ReadonlySet<number>
    expect([...collapse(new Set([1, 2, 3]))]).toEqual([2, 3])
    expect(focus).toHaveBeenCalledWith({ preventScroll: true })
    card.remove()
  })
})
