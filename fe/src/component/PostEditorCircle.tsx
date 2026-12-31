import { useEffect, useRef, useState } from 'react'
import type { Circle } from '../model/Circle.ts'
import type { CoeditSetting } from '../model/circlePostApi.ts'
import { PostType } from '../model/Post.ts'
import type { CircleLinkState } from '../model/useCircleLink.ts'
import { type CirclesToPublish, useCirclesToPublish } from '../model/useCirclesToPublish.ts'
import { CircleActions } from './CircleActions.tsx'
import { CircleChoiceDialog } from './CircleChoiceDialog.tsx'
import { CoeditToggle } from './CoeditToggle.tsx'
import './PostEditorCircle.css'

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

/** A page or a template shows no circle; a new post with no circle to publish to shows none either, once the list has loaded. */
function isHidden(contentType: PostType, ready: boolean, circle: string | null, multiCircle: boolean, publishableCount: number): boolean {
  return contentType !== PostType.POST || (ready && circle === null && !multiCircle && publishableCount === 0)
}

/** The circle's name: a label for a circle, plain text for 써클 없음 (#148). */
function CircleName({ name, labelled }: { name: string; labelled: boolean }) {
  return <span className={labelled ? 'post-editor-circle-name' : undefined}>{name}</span>
}

interface CircleNoteProps {
  contentType: PostType
  /** The circle the post is in, or for a new post the one it will be saved in; null for none. */
  circle: string | null
  /** Whether the post is listed in several circles: the note says so, and there is nothing to change. */
  multiCircle: boolean
  /** Whether the post is saved; the circle of a new post is chosen only before its first save. */
  saved: boolean
  onChoose: (slug: string | null) => void
  /** Whether the post is published. */
  published: boolean
  /** The visitor is the author of the saved post, who alone may move or copy it. */
  author: boolean
  /** The saved slug of the post. */
  slug: string
  /** Whether there are changes not saved yet. */
  unsaved: boolean
  readVersion: () => number
}

/**
 * The circle name on the save status line under the title (#146): the name only, several circles as 여러 써클, and before the first save
 * the 변경 control that opens the choice. 변경 is not a Tab stop; it takes the focus back once its popup closes, so the keyboard stays
 * where it was. A new post with no circle to publish to shows nothing, and a circle the writer can no longer publish to falls back to
 * 써클 없음 once the list has loaded.
 */
export function CircleNote({ contentType, circle, multiCircle, saved, onChoose, published, author, slug, unsaved, readVersion }: CircleNoteProps) {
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
  if (isHidden(contentType, ready, circle, multiCircle, publishable.length)) {
    return null
  }
  return (
    <>
      <span className="post-editor-circle">
        <CircleName name={multiCircle ? '여러 써클' : nameOf(circle, joined)} labelled={multiCircle || circle !== null} />
        {!saved && !multiCircle && (
          <button ref={button} type="button" tabIndex={-1} className="post-editor-circle-action" onClick={() => updateChoosing(true)}>
            변경
          </button>
        )}
        {saved && <CircleActions author={author} multiCircle={multiCircle} circle={circle} published={published} slug={slug} unsaved={unsaved}
          circles={publishable} readVersion={readVersion} />}
      </span>
      {choosing && (
        <CircleChoiceDialog current={circle} circles={publishable}
          onChoose={(slug) => {
            onChoose(slug)
            updateChoosing(false)
          }}
          onClose={() => updateChoosing(false)} />
      )}
    </>
  )
}

interface PostEditorCoeditProps {
  contentType: PostType
  link: CircleLinkState
  /** The co-editing setting of a post linked to exactly one circle; absent otherwise, and then no toggle shows. */
  coedit?: CoeditSetting
}

/** The co-editing toggle of a post linked to one circle, for its author; it keeps its place under the title. */
export function PostEditorCoedit({ contentType, link, coedit }: PostEditorCoeditProps) {
  if (contentType !== PostType.POST || link.postId === null || coedit?.isAuthor !== true) {
    return null
  }
  return <CoeditToggle circleSlug={coedit.circleSlug} postId={link.postId} initial={coedit.allowCoedit} />
}
