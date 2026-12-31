import { lazy, Suspense } from 'react'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { type EditRights, FULL_EDIT_RIGHTS, type PostInput, type PostStarter, type PostType } from '../model/Post.ts'
import type { TemplateKept } from '../model/Template.ts'
import { type CircleLink, useCircleLink } from '../model/useCircleLink.ts'
import { useIdleInterval } from '../model/useIdleInterval.ts'
import { type PostStart, usePostVersion } from '../model/usePostVersion.ts'
import { useSavePost } from '../model/useSavePost.ts'
import type { CoeditSetting } from '../model/circlePostApi.ts'
import { useTemplateSave } from '../model/useTemplateSave.ts'

/** The MDX editor is large, so it loads only when the writing area is opened and reading pages stay light. */
const PostEditor = lazy(() => import('../component/PostEditor.tsx').then((module) => ({ default: module.PostEditor })))

interface PostWriterProps {
  /** The post to revise: the editor starts with it and saves update it. Without it, a new post is written. */
  initial?: PostInput
  /** Where the saved post is read: a page is read at /page/{slug}. A new post is a post. */
  contentType?: PostType
  /** For a new post: the title and slug to start from. Ignored when `initial` is given. */
  starter?: PostStarter
  /** For a new post: the slug of the template to start from. Ignored when `initial` is given. */
  template?: string
  /** For a post that exists: its id and stored status, which decide the circle controls of the editor. */
  circle?: CircleLink
  /** For a new post: the slug of the circle the publish control starts on, from /write?circle=. */
  circleSlug?: string | null
  /** For a template being revised: its purpose and patterns, null when it has none. Left out for a post or a page. */
  templateKept?: TemplateKept
  /** For a post that exists: the rights of the visitor over it. Left out for a new post, which the author has in full. */
  rights?: EditRights
  /** For a post linked to exactly one circle: its co-editing setting, which the author may change. */
  coedit?: CoeditSetting
}

/** What the editor of a post that exists starts from: its version and the body it was read with. */
function startOf(initial: PostInput): PostStart {
  return { version: initial.version ?? 0, base: { title: initial.title, content: initial.content, hashTags: initial.hashTags ?? '' } }
}

/** The content area for /write and /edit/{slug}: the editor, saving through the backend; a template keeps its purpose and patterns too. */
export function PostWriter({ initial, contentType, starter, template, circle, circleSlug, templateKept, rights, coedit }: PostWriterProps) {
  const postVersion = usePostVersion(initial === undefined ? null : startOf(initial))
  const idleMinutes = useIdleInterval()
  const link = useCircleLink(circle, circleSlug ?? null)
  const { state, save, remove } = useSavePost(initial?.slug ?? null, postVersion, link.adopt)
  const templateSave = useTemplateSave(save, templateKept)
  return (
    <Suspense fallback={<StatusMessage>편집기를 불러오는 중…</StatusMessage>}>
      <PostEditor saveState={state} onSave={templateSave.save} onRemove={remove} initial={initial} contentType={contentType}
        circle={link} rights={rights ?? FULL_EDIT_RIGHTS} coedit={coedit}
        starter={starter} initialTemplate={template} templateInfo={templateSave.info} postVersion={postVersion} idleMinutes={idleMinutes} />
    </Suspense>
  )
}
