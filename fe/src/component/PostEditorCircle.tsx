import { type Ref, useEffect, useRef, useState } from 'react'
import { buttonClassName, Text } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import type { CoeditSetting } from '../model/circlePostApi.ts'
import { PostType } from '../model/Post.ts'
import type { CircleLinkState } from '../model/useCircleLink.ts'
import { type CirclesToPublish, useCirclesToPublish } from '../model/useCirclesToPublish.ts'
import { CircleChoiceDialog } from './CircleChoiceDialog.tsx'
import { CoeditToggle } from './CoeditToggle.tsx'
import './PostEditorCircle.css'

interface PostEditorCircleProps {
  /** Only a post is listed in a circle; a page or template shows nothing here. */
  contentType: PostType
  link: CircleLinkState
  /** The co-editing setting of a post linked to exactly one circle; absent otherwise, and then no toggle shows. */
  coedit?: CoeditSetting
  /** The circle the post is in, or for a new post the one it will be saved in; null for none. */
  circle: string | null
  /** Whether the post is listed in several circles: the line says so, and its publish control cannot change it. */
  multiCircle: boolean
  /** Whether the post is published, to its circle or to everyone. */
  published: boolean
  /** Whether the post is saved; the circle of a new post is chosen only before its first save. */
  saved: boolean
  onChoose: (slug: string | null) => void
}

interface CircleLineProps {
  name: string
  circle: string | null
  multiCircle: boolean
  published: boolean
  saved: boolean
  onChange: () => void
  buttonRef: Ref<HTMLButtonElement>
}

/** The circles the writer may publish to, and every circle the writer is in, for the name of the circle the post is in. */
function listsOf(circles: CirclesToPublish): { publishable: Circle[]; joined: Circle[] } {
  return circles.phase === 'ready' ? { publishable: circles.circles, joined: circles.joined } : { publishable: [], joined: [] }
}

/** The name of the circle the post is in: 써클 없음 for none, else the name among the writer's circles, or the slug when it is not there. */
function nameOf(circle: string | null, joined: Circle[]): string {
  if (circle === null) {
    return '써클 없음'
  }
  return joined.find((found) => found.slug === circle)?.name ?? circle
}

/** The state words after a circle's name: 초안 for a draft; 게시됨 in a circle, 공개됨 in no circle once published. */
function stateOf(published: boolean, circle: string | null): string {
  if (!published) {
    return '초안'
  }
  return circle === null ? '공개됨' : '게시됨'
}

/**
 * The line under the title. Before the first save it shows only the name, with 변경 beside it; once saved, the name and the state.
 * A multi-circle post says so instead.
 */
function CircleLine({ name, circle, multiCircle, published, saved, onChange, buttonRef }: CircleLineProps) {
  const state = saved && !multiCircle ? ` · ${stateOf(published, circle)}` : ''
  const line = multiCircle ? '여러 써클 · 게시됨' : `${name}${state}`
  return (
    <div className="post-editor-circle">
      <Text variant="small" tone="tertiary">{line}</Text>
      {!saved && !multiCircle && (
        <button ref={buttonRef} type="button" className={buttonClassName({ variant: 'link', size: 'sm' })} onClick={onChange}>변경</button>
      )}
    </div>
  )
}

/** The co-editing toggle of a post linked to one circle, for its author. */
function CoeditLine({ link, coedit }: { link: CircleLinkState; coedit?: CoeditSetting }) {
  if (link.postId === null || coedit?.isAuthor !== true) {
    return null
  }
  return <CoeditToggle circleSlug={coedit.circleSlug} postId={link.postId} initial={coedit.allowCoedit} />
}

/**
 * The circle side of the editor, for a post: the line, the popup that picks the circle of a new post, and the co-editing toggle.
 * A new post with no circle to publish to shows nothing, and a circle the writer can no longer publish to falls back to 써클 없음.
 */
export function PostEditorCircle({ contentType, link, coedit, circle, multiCircle, published, saved, onChoose }: PostEditorCircleProps) {
  const [choosing, updateChoosing] = useState(false)
  const button = useRef<HTMLButtonElement>(null)
  const wasChoosing = useRef(false)
  const circles = useCirclesToPublish()
  const { publishable, joined } = listsOf(circles)
  const ready = circles.phase === 'ready'
  const allowed = circle === null || publishable.some((found) => found.slug === circle)
  useEffect(() => {
    if (!saved && ready && !allowed) {
      onChoose(null)
    }
  }, [saved, ready, allowed, onChoose])
  useEffect(() => {
    if (choosing) {
      wasChoosing.current = true
    } else if (wasChoosing.current) {
      wasChoosing.current = false
      button.current?.focus()
    }
  }, [choosing])
  const hidden = contentType !== PostType.POST || (ready && circle === null && !multiCircle && publishable.length === 0)
  if (hidden) {
    return null
  }
  return (
    <>
      <CircleLine name={nameOf(circle, joined)} circle={circle} multiCircle={multiCircle} published={published} saved={saved}
        onChange={() => updateChoosing(true)} buttonRef={button} />
      {choosing && (
        <CircleChoiceDialog current={circle} circles={publishable}
          onChoose={(slug) => {
            onChoose(slug)
            updateChoosing(false)
          }}
          onClose={() => updateChoosing(false)} />
      )}
      <CoeditLine link={link} coedit={coedit} />
    </>
  )
}
