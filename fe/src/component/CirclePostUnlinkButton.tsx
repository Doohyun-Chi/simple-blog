import { useState } from 'react'
import { Button, confirm, Text } from 'design-system'
import { UnlinkResult } from '../model/circlePostApi.ts'

const UNLINK_QUESTION =
  '이 글을 이 써클에서 해제할까요? 글은 지워지지 않습니다. 다른 써클에 연결되어 있지 않으면 써클 없는 초안이 되어, 작성자가 공개할 수 있게 됩니다.'

/** The words for a failed unlink: a 403 and a 404 each say what went wrong. */
const UNLINK_FAILURE_TEXT: Record<Exclude<UnlinkResult, typeof UnlinkResult.REMOVED>, string> = {
  forbidden: '작성자 또는 게시 권한이 있는 멤버만 연결을 해제할 수 있습니다.',
  missing: '이 써클에 연결된 글이 아니거나 써클 멤버가 아닙니다.',
  failed: '연결을 해제하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

interface CirclePostUnlinkButtonProps {
  onUnlink: () => Promise<UnlinkResult>
}

/** The control that takes a post off the circle, after the writer confirms. A failure stays on the row, in words. */
export function CirclePostUnlinkButton({ onUnlink }: CirclePostUnlinkButtonProps) {
  const [failure, setFailure] = useState<Exclude<UnlinkResult, typeof UnlinkResult.REMOVED> | null>(null)

  async function unlink() {
    if (!(await confirm(UNLINK_QUESTION, { danger: true }))) {
      return
    }
    const result = await onUnlink()
    if (result !== UnlinkResult.REMOVED) {
      setFailure(result)
    }
  }

  return (
    <>
      <Button variant="danger" onClick={() => void unlink()}>연결 해제</Button>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{UNLINK_FAILURE_TEXT[failure]}</Text>}
    </>
  )
}
