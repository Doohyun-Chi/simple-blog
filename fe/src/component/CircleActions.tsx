import { useRef, useState } from 'react'
import type { Circle } from '../model/Circle.ts'
import { CirclePostAction } from '../model/circlePostApi.ts'
import { editPath } from '../model/routePath.ts'
import { CirclePostDialog } from './CirclePostDialog.tsx'

interface OpenedDialog {
  action: CirclePostAction
  /** The version the editor read when the dialog opened, which a move carries. */
  version: number
}

const ACTION_LABEL: Record<CirclePostAction, string> = { move: '이동', copy: '복사' }

interface CircleActionsProps {
  /** Whether the visitor is the author, who alone may move or copy the post. */
  author: boolean
  /** Whether the post is listed in several circles: it cannot move, and nothing is offered. */
  multiCircle: boolean
  /** The circle the post is in now, null for none. */
  circle: string | null
  /** Whether the post is published; a public post in no circle can only be copied (#148). */
  published: boolean
  /** The saved slug of the post. */
  slug: string
  /** Whether there are changes not saved yet; the buttons wait for the save. */
  unsaved: boolean
  /** The circles the writer may publish to. */
  circles: Circle[]
  readVersion: () => number
}

/**
 * 이동 and 복사 beside the circle name (#146): the author's own actions on a saved post. They are not Tab stops. A move leaves the
 * circle, so the editor reloads with the post as it now is; a copy opens the new draft. The popup returns the focus to the button that
 * opened it.
 */
export function CircleActions({ author, multiCircle, circle, published, slug, unsaved, circles, readVersion }: CircleActionsProps) {
  const [opened, updateOpened] = useState<OpenedDialog | null>(null)
  const opener = useRef<HTMLButtonElement | null>(null)
  const targets = circles.filter((found) => found.slug !== circle)
  if (!author || multiCircle || targets.length === 0) {
    return null
  }
  function open(action: CirclePostAction, element: HTMLButtonElement) {
    opener.current = element
    updateOpened({ action, version: readVersion() })
  }
  function close() {
    updateOpened(null)
    opener.current?.focus()
  }
  return (
    <>
      {(circle !== null || !published) && <ActionButton action={CirclePostAction.MOVE} disabled={unsaved} onOpen={open} />}
      <ActionButton action={CirclePostAction.COPY} disabled={unsaved} onOpen={open} />
      {opened !== null && (
        <CirclePostDialog action={opened.action} postSlug={slug} circles={targets} version={opened.version}
          canTakeComments={circle !== null} onMoved={() => window.location.reload()}
          onCopied={(copySlug) => window.location.assign(editPath(copySlug))} onClose={close} />
      )}
    </>
  )
}

function ActionButton({ action, disabled, onOpen }: {
  action: CirclePostAction
  disabled: boolean
  onOpen: (action: CirclePostAction, element: HTMLButtonElement) => void
}) {
  return (
    <button type="button" tabIndex={-1} disabled={disabled} className="post-editor-circle-action"
      onClick={(event) => onOpen(action, event.currentTarget)}>
      {ACTION_LABEL[action]}
    </button>
  )
}
