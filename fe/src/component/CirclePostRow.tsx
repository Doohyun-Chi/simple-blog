import { dayOf, type PostSummary, PostType, readerSlug, shownDateOf, statusLabelOf } from '../model/Post.ts'
import { contentPath } from '../model/route.ts'
import './CirclePostRow.css'

/** One post listed in a circle: its title linking to the body, its status tag, its author and its date. */
export function CirclePostRow({ post }: { post: PostSummary }) {
  const tag = statusLabelOf(post.status)
  return (
    <li className="circle-post-row">
      <a className="circle-post-row-link" href={contentPath(PostType.POST, readerSlug(post.slug))}>{post.title}</a>
      {tag !== null && <span className="circle-post-row-tag">{tag}</span>}
      {post.author !== null && <span className="circle-post-row-author" title={post.author}>{post.author}</span>}
      <time className="circle-post-row-date" dateTime={shownDateOf(post)}>{dayOf(shownDateOf(post))}</time>
    </li>
  )
}
