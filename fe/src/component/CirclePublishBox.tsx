import { useState } from 'react'
import { Button, Select, Text } from 'design-system'
import { PublishResult, publishToCircle } from '../model/circlePostApi.ts'
import { PostStatus } from '../model/Post.ts'
import { useCirclesToPublish } from '../model/useCirclesToPublish.ts'
import './CirclePublishBox.css'

/** The words for a refused publish. A 409 is a published post, or a post already listed in the circle, told apart by the post's status. */
const PUBLISH_FAILURE_TEXT = {
  forbidden: '이 써클에 게시할 권한이 없습니다.',
  missing: '이 글을 게시할 수 없습니다. 써클 멤버이고 내 글인지 확인해 주세요.',
  published: '발행된 글은 먼저 초안으로 돌린 뒤 써클에 게시할 수 있습니다.',
  linked: '이미 이 써클에 연결된 글입니다.',
  failed: '게시하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

/** The words of a refused publish of a post with this stored status. */
function failureTextOf(result: Exclude<PublishResult, typeof PublishResult.PUBLISHED>, status: PostStatus | null): string {
  if (result !== PublishResult.CONFLICT) {
    return PUBLISH_FAILURE_TEXT[result === PublishResult.FORBIDDEN ? 'forbidden' : result === PublishResult.MISSING ? 'missing' : 'failed']
  }
  return status === PostStatus.PUBLISH ? PUBLISH_FAILURE_TEXT.published : PUBLISH_FAILURE_TEXT.linked
}

interface CirclePublishBoxProps {
  postId: number
  status: PostStatus | null
  /** Called once the post is listed in the circle, so the editor shows it as private. */
  onPublished: () => void
}

/**
 * Publishes the saved post to one of the circles the writer may publish to (PUBLISH). Shows nothing when there is no such circle
 * or the list did not load.
 */
export function CirclePublishBox({ postId, status, onPublished }: CirclePublishBoxProps) {
  const circles = useCirclesToPublish()
  const [slug, updateSlug] = useState('')
  const [failure, updateFailure] = useState<string | null>(null)
  if (circles.phase !== 'ready' || circles.circles.length === 0) {
    return null
  }
  async function publish() {
    const result = await publishToCircle(slug, postId)
    if (result === PublishResult.PUBLISHED) {
      updateFailure(null)
      onPublished()
      return
    }
    updateFailure(failureTextOf(result, status))
  }
  return (
    <div className="circle-publish">
      <Select name="circle" aria-label="게시할 써클" value={slug} onChange={(event) => updateSlug(event.target.value)}>
        <option value="">써클 선택</option>
        {circles.circles.map((circle) => <option key={circle.slug} value={circle.slug}>{circle.name}</option>)}
      </Select>
      <Button disabled={slug === ''} onClick={() => void publish()}>써클에 게시</Button>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
    </div>
  )
}
