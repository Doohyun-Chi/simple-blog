import { Checkbox } from 'design-system'
import { useState } from 'react'
import { CoeditResult, setCircleCoedit } from '../model/circlePostApi.ts'
import { FieldHint } from './PostEditorNotes.tsx'

const COEDIT_FAILURE_TEXT = '공동 편집 설정을 저장하지 못했습니다. 다시 시도해 주세요.'

interface CoeditToggleProps {
  circleSlug: string
  postId: number
  /** The setting the post's link holds when the editor opens. */
  initial: boolean
}

/** The control of the author that lets the circle's co-editors change the post's body. */
export function CoeditToggle({ circleSlug, postId, initial }: CoeditToggleProps) {
  const [allowed, updateAllowed] = useState(initial)
  const [failed, updateFailed] = useState(false)
  async function change(next: boolean) {
    const result = await setCircleCoedit(circleSlug, postId, next)
    updateFailed(result !== CoeditResult.SAVED)
    if (result === CoeditResult.SAVED) {
      updateAllowed(next)
    }
  }
  return (
    <>
      <Checkbox name="coedit" label="공동 편집 허용" checked={allowed} onChange={(event) => void change(event.target.checked)} />
      {failed && <FieldHint note={COEDIT_FAILURE_TEXT} />}
    </>
  )
}
