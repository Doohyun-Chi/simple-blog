import { useState } from 'react'
import { Button, confirm, Text } from 'design-system'
import { circleFailureOf, leaveCircle } from '../model/circleApi.ts'
import { CIRCLE_PATH } from '../model/routePath.ts'
import { clearSelectedCircle } from '../model/selectedCircle.ts'

const LEAVE_QUESTION =
  '이 써클에서 탈퇴할까요? 내가 이 써클의 글에 가진 편집 권한이 사라집니다. ' + '쓴 글과 이력은 남습니다.'

/** After leaving, the list of the circles the user still belongs to; the left circle is no longer selected. */
function goToCircleList(): void {
  clearSelectedCircle()
  window.location.assign(CIRCLE_PATH)
}

interface CircleLeaveButtonProps {
  slug: string
}

/** The 탈퇴 control of the requester's own membership. The last Captain is answered 409, and that message is shown here. */
export function CircleLeaveButton({ slug }: CircleLeaveButtonProps) {
  const [failure, setFailure] = useState<string | null>(null)

  async function leave() {
    if (!(await confirm(LEAVE_QUESTION, { danger: true }))) {
      return
    }
    try {
      await leaveCircle(slug)
      goToCircleList()
    } catch (error) {
      setFailure(circleFailureOf(error))
    }
  }

  return (
    <div className="circle-leave">
      <Button variant="danger" onClick={() => void leave()}>탈퇴</Button>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
    </div>
  )
}
