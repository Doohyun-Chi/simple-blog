import { StatusMessage } from '../component/StatusMessage.tsx'
import { type PostBody, type PostInput, PostStatus, PostType, type SettablePostStatus } from '../model/Post.ts'
import type { CoeditSetting } from '../model/circlePostApi.ts'
import { keptOf } from '../model/Template.ts'
import { useListOfTemplates } from '../model/useListOfTemplates.ts'
import { usePostBody } from '../model/usePostBody.ts'
import { PostWriter } from './PostWriter.tsx'

/** The stored status as the editor knows it: only publish matters, anything else (draft, private) can be published. */
function statusOf(status: PostStatus): SettablePostStatus {
  return status === PostStatus.PUBLISH ? PostStatus.PUBLISH : PostStatus.DRAFT
}

/** The editor of a template, once its purpose and patterns are read from the template list (none when it is not listed). */
function TemplateReviser({ initial }: { initial: PostInput }) {
  const list = useListOfTemplates()
  if (list.state === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  const templates = list.state === 'loaded' ? list.value.templates : []
  const listed = templates.find((template) => template.mine && template.slug === initial.slug)
  return <PostWriter initial={initial} contentType={PostType.TEMPLATE} templateKept={keptOf(listed)} />
}

/** The co-editing setting of a post linked to exactly one circle; undefined for none or for several, as the body then leaves it out. */
function coeditOf(post: PostBody): CoeditSetting | undefined {
  if (post.circleSlug === undefined || post.allowCoedit === undefined) {
    return undefined
  }
  return { circleSlug: post.circleSlug, allowCoedit: post.allowCoedit, isAuthor: post.canEdit }
}

/** The editor with a loaded post, page or template. */
function LoadedReviser({ post, slug }: { post: PostBody; slug: string }) {
  const initial = { title: post.title, slug, content: post.content, status: statusOf(post.status), hashTags: post.hashTags, version: post.version }
  if (post.type === PostType.TEMPLATE) {
    return <TemplateReviser initial={initial} />
  }
  const circle = post.type === PostType.POST ? { postId: post.id, status: post.status, circleSlug: post.circleSlug } : undefined
  const rights = { canManage: post.canManage, canRemove: post.canEdit }
  return <PostWriter initial={initial} contentType={post.type} circle={circle} rights={rights} coedit={coeditOf(post)} />
}

interface PostReviserProps {
  slug: string
}

/** The content area for /edit/{slug}: loads the post and opens the editor with it. */
export function PostReviser({ slug }: PostReviserProps) {
  const post = usePostBody(slug)
  switch (post.state) {
    case 'loading':
      return <StatusMessage>불러오는 중…</StatusMessage>
    case 'failed':
      return <StatusMessage>글을 불러오지 못했습니다.</StatusMessage>
    case 'loaded':
      if (!post.value.canEditBody) {
        return <StatusMessage>이 글을 편집할 권한이 없습니다.</StatusMessage>
      }
      return <LoadedReviser post={post.value} slug={slug} />
  }
}
