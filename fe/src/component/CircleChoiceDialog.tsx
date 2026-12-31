import { useState } from 'react'
import { Button, Text } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import { ChoiceRow } from './ChoiceRow.tsx'
import { ModalDialog } from './ModalDialog.tsx'
import './CircleChoiceDialog.css'

interface CircleChoiceDialogProps {
  /** The circle the new post is in now, null for none. */
  current: string | null
  /** The circles the writer may publish to. */
  circles: Circle[]
  /** Called with the chosen circle, null for none, when the writer applies the choice. */
  onChoose: (slug: string | null) => void
  onClose: () => void
}

/**
 * The popup that picks the circle a new post is saved in, laid out like the template popup: a list of radio rows, then 취소 and 적용.
 * Only the writer's publishing circles and 써클 없음 are offered.
 */
export function CircleChoiceDialog({ current, circles, onChoose, onClose }: CircleChoiceDialogProps) {
  const [picked, updatePicked] = useState<string | null>(current)
  return (
    <ModalDialog label="글을 넣을 써클" onClose={onClose}>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); onChoose(picked) }}>
        <Text variant="label">써클 선택</Text>
        <div className="circle-choice-choices" role="radiogroup" aria-label="써클">
          <ChoiceRow group="circle" value={null} checked={picked === null} onChoose={updatePicked} name="써클 없음" />
          {circles.map((circle) => (
            <ChoiceRow key={circle.slug} group="circle" value={circle.slug} checked={picked === circle.slug} onChoose={updatePicked}
              name={circle.name} />
          ))}
        </div>
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>취소</Button>
          <Button type="submit" variant="primary">적용</Button>
        </div>
      </form>
    </ModalDialog>
  )
}
