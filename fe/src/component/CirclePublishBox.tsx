import { useState } from 'react'
import { Button, Select, Text } from 'design-system'
import { PublishResult, publishToCircle } from '../model/circlePostApi.ts'
import type { Circle } from '../model/Circle.ts'
import { PostStatus } from '../model/Post.ts'
import { type CirclesToPublish, useCirclesToPublish } from '../model/useCirclesToPublish.ts'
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

/** One entry of the select: the circle's slug and the name it shows. */
interface CircleOption {
  slug: string
  label: string
}

/** The circles the box can publish to (PUBLISH), and every circle the writer is in, for a linked circle's name. */
function listsOf(circles: CirclesToPublish): { publishable: Circle[]; joined: Circle[] } {
  return circles.phase === 'ready' ? { publishable: circles.circles, joined: circles.joined } : { publishable: [], joined: [] }
}

/**
 * The select's options: the writer's publishing circles, and the linked circle first even without PUBLISH there. Its name is taken
 * from the writer's circles, and the slug when it is not among them.
 */
function optionsOf(publishable: Circle[], joined: Circle[], linkedSlug: string | null): CircleOption[] {
  const options = publishable.map((circle) => ({ slug: circle.slug, label: circle.name }))
  if (linkedSlug === null || options.some((option) => option.slug === linkedSlug)) {
    return options
  }
  const label = joined.find((circle) => circle.slug === linkedSlug)?.name ?? linkedSlug
  return [{ slug: linkedSlug, label }, ...options]
}

/**
 * The circle the box starts on: the one the post is linked to; else the default when it is one of the writer's publishing circles and
 * the post has not been published there in this session.
 */
function startingSlugOf(publishable: Circle[], linked: LinkState, defaultSlug: string | null): string {
  if (linked.slug !== null) {
    return linked.slug
  }
  if (defaultSlug === null || linked.published.includes(defaultSlug)) {
    return ''
  }
  return publishable.find((circle) => circle.slug === defaultSlug)?.slug ?? ''
}

/** Where the post is linked: its one circle when it is known, and the circles it was published to in this editor session. */
interface LinkState {
  slug: string | null
  published: string[]
}

interface CirclePublishBoxProps {
  postId: number
  status: PostStatus | null
  /** The circle the post is linked to, when it is linked to exactly one; null for none or for several. */
  linkedSlug: string | null
  /** The circle the box starts on when the post is not linked, used only when the writer may publish to it. */
  defaultSlug: string | null
  /** Called with the circle the post was listed in, so the editor shows that circle as linked and the post as private. */
  onPublished: (slug: string) => void
}

/**
 * Publishes the saved post to a circle the writer may publish to (PUBLISH). The circle the post is linked to shows as "게시됨" and
 * cannot be published to again. Shows nothing when there is no such circle and the post is not linked to one.
 */
export function CirclePublishBox({ postId, status, linkedSlug, defaultSlug, onPublished }: CirclePublishBoxProps) {
  const circles = useCirclesToPublish()
  const [picked, updatePicked] = useState<string | null>(null)
  const [failure, updateFailure] = useState<string | null>(null)
  const [published, updatePublished] = useState<string[]>([])
  const { publishable, joined } = listsOf(circles)
  const options = optionsOf(publishable, joined, linkedSlug)
  if (options.length === 0) {
    return null
  }
  const linked: LinkState = { slug: linkedSlug, published }
  const slug = picked ?? startingSlugOf(publishable, linked, defaultSlug)
  const linkedHere = slug !== '' && (slug === linkedSlug || published.includes(slug))
  async function publish() {
    const result = await publishToCircle(slug, postId)
    if (result === PublishResult.PUBLISHED) {
      updateFailure(null)
      updatePicked(null)
      updatePublished((now) => [...now, slug])
      onPublished(slug)
      return
    }
    updateFailure(failureTextOf(result, status))
  }
  return (
    <div className="circle-publish">
      <Select className="circle-publish-select" name="circle" aria-label="게시할 써클" value={slug}
        onChange={(event) => updatePicked(event.target.value)}>
        <option value="">써클 선택</option>
        {options.map((option) => <option key={option.slug} value={option.slug}>{option.label}</option>)}
      </Select>
      <Button disabled={slug === '' || linkedHere} onClick={() => void publish()}>{linkedHere ? '게시됨' : '써클에 게시'}</Button>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
    </div>
  )
}
