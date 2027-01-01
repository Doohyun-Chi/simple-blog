import { dayOf, type PostSummary, PostType, readerSlug, shownDateOf, statusLabelOf } from '../model/Post.ts'
import type { UnlinkResult } from '../model/circlePostApi.ts'
import { contentPath } from '../model/routePath.ts'
import { CirclePostUnlinkButton } from './CirclePostUnlinkButton.tsx'
import './CirclePostRow.css'

interface CirclePostRowProps {
  post: PostSummary
  canUnlink: boolean
  onUnlink: (postId: number) => Promise<UnlinkResult>
}

/** One post listed in a circle: its title linking to the body, its status tag, its author, its date, and the unlink control if shown. */
export function CirclePostRow({ post, canUnlink, onUnlink }: CirclePostRowProps) {
  const tag = statusLabelOf(post.status)
  return (
    <li className="circle-post-row">
      <a className="circle-post-row-link" href={contentPath(PostType.POST, readerSlug(post.slug))}>{post.title}</a>
      {tag !== null && <span className="circle-post-row-tag">{tag}</span>}
      {post.author !== null && <span className="circle-post-row-author" title={post.author}>{post.author}</span>}
      <time className="circle-post-row-date" dateTime={shownDateOf(post)}>{dayOf(shownDateOf(post))}</time>
      <span className="circle-post-row-unlink">
        {canUnlink && <CirclePostUnlinkButton onUnlink={() => onUnlink(post.id)} />}
      </span>
    </li>
  )
}
