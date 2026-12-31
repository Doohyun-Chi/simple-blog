import { Button, Text } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './CircleChoiceDialog.css'

interface CircleChoiceDialogProps {
  /** The circle the new post is in now, null for none. */
  current: string | null
  /** The circles the writer may publish to. */
  circles: Circle[]
  onChoose: (slug: string | null) => void
  onClose: () => void
}

/** The dialog that picks the circle a new post is saved in: one of the circles the writer may publish to, or none. */
export function CircleChoiceDialog({ current, circles, onChoose, onClose }: CircleChoiceDialogProps) {
  return (
    <ModalDialog label="글을 넣을 써클" onClose={onClose}>
      <div className="circle-choice">
        <Text variant="heading">써클 선택</Text>
        <Text variant="small" tone="tertiary">첫 저장 전에만 바꿀 수 있습니다.</Text>
        <ul className="circle-choice-list">
          <li><Button variant={current === null ? 'primary' : 'secondary'} onClick={() => onChoose(null)}>써클 없음</Button></li>
          {circles.map((circle) => (
            <li key={circle.slug}>
              <Button variant={circle.slug === current ? 'primary' : 'secondary'} onClick={() => onChoose(circle.slug)}>{circle.name}</Button>
            </li>
          ))}
        </ul>
        <div className="circle-choice-actions">
          <Button variant="ghost" onClick={onClose}>닫기</Button>
        </div>
      </div>
    </ModalDialog>
  )
}
