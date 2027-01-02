import { type Dispatch, type RefObject, type SetStateAction, useEffect, useRef } from 'react'

/** How this reader handled an issue: `saved` is announced when it leaves, `refused` only moves the focus. */
export type HandoffMark = 'saved' | 'refused'

/** What the answer section holds, and what happens to a card that leaves it. */
export interface HandoffOptions {
  /** The ids of the cards in the answer section, in order. */
  cardIds: number[]
  /** The ids whose form is open. A card whose form closed and left the section moves the focus; it is announced only when saved. */
  openIds: ReadonlySet<number>
  /** The marks of the writes made on this reader's cards. A mark stays while its card is here with its form open. */
  handled: RefObject<Map<number, HandoffMark>>
  updateExpanded: Dispatch<SetStateAction<ReadonlySet<number>>>
  /** Called when one of the reader's saved issues left the section, so the page can say so. */
  onHandedOff: () => void
}

/** The ids left out of a set, as a new set. */
function withoutIds(ids: ReadonlySet<number>, removed: number[]): ReadonlySet<number> {
  return new Set([...ids].filter((id) => !removed.includes(id)))
}

/**
 * A mark stays while its card is still in the section with its form open, so it is announced when the card leaves. Every other
 * mark is used up by this render.
 */
function keepMarksOfOpenCards(marks: Map<number, HandoffMark>, cardIds: number[], openIds: ReadonlySet<number>): void {
  marks.forEach((_, id) => {
    if (!cardIds.includes(id) || !openIds.has(id)) {
      marks.delete(id)
    }
  })
}

/** The ids that were in the section before and are not any more. */
function leftOf(before: number[], now: number[]): number[] {
  const current = new Set(now)
  return before.filter((id) => !current.has(id))
}

/**
 * Moves focus to the card after the one that left: the next one, else the one before, else the heading of the section. The focus
 * never scrolls, so the reader stays where they were.
 */
function focusAfter(before: number[], now: number[], leftId: number): void {
  const current = new Set(now)
  const index = before.indexOf(leftId)
  const next = before.slice(index + 1).find((id) => current.has(id))
  const previous = before.slice(0, index).reverse().find((id) => current.has(id))
  const target = next ?? previous
  const element = target === undefined
    ? document.getElementById('architecture-answer-title')
    : document.getElementById(`issue-${target}`)
  element?.focus({ preventScroll: true })
}

/**
 * When cards leave the answer section: a card is collapsed in the full list and the focus moves on. A card the reader saved is
 * announced too. A refused card, or one whose open form closed without a saved change, only moves the focus.
 */
export function useAnswerHandoff({ cardIds, openIds, handled, updateExpanded, onHandedOff }: HandoffOptions): void {
  const previous = useRef(cardIds)
  const previousOpen = useRef(openIds)
  useEffect(() => {
    const before = previous.current
    const left = leftOf(before, cardIds)
    const openBefore = previousOpen.current
    previous.current = cardIds
    previousOpen.current = openIds
    if (left.length > 0) {
      updateExpanded((prev) => withoutIds(prev, left))
      const moved = left.filter((id) => handled.current.has(id) || openBefore.has(id))
      if (moved.length > 0) {
        focusAfter(before, cardIds, moved[0])
      }
      if (left.some((id) => handled.current.get(id) === 'saved')) {
        onHandedOff()
      }
    }
    keepMarksOfOpenCards(handled.current, cardIds, openIds)
  })
}
