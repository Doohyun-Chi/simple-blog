import { useState } from 'react'
import type { DecisionIssue } from './Decision.ts'
import { answerCardsOf, answerListOf, pinnedOf } from './decisionRules.ts'

/** The answers of the board, and the cards shown: the answers plus the issues kept in place by an open form. */
export interface AnswerCards {
  answering: DecisionIssue[]
  cards: DecisionIssue[]
}

interface PinMemo {
  openKey: string
  answeringKey: string
  pinned: ReadonlySet<number>
}

/** The answer cards of the screen. A form that opened on an answer keeps its card until the form closes (see pinnedOf). */
export function useAnswerCards(issues: DecisionIssue[], openIds: ReadonlySet<number>): AnswerCards {
  const answering = answerListOf(issues)
  const openKey = [...openIds].join(',')
  const answeringKey = answering.map((issue) => issue.id).join(',')
  const [memo, updateMemo] = useState<PinMemo>(() => ({ openKey, answeringKey, pinned: new Set() }))
  let pinned = memo.pinned
  if (memo.openKey !== openKey || memo.answeringKey !== answeringKey) {
    pinned = pinnedOf(memo.pinned, openIds, new Set(answering.map((issue) => issue.id)))
    updateMemo({ openKey, answeringKey, pinned })
  }
  return { answering, cards: answerCardsOf(issues, pinned) }
}
