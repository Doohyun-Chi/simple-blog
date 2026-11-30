import { dayOf, type PostSummary, PostType, readerSlug, shownDateOf, statusLabelOf } from '../model/Post.ts'
import { contentPath } from '../model/route.ts'
import { PostSummaryLikes } from './PostSummaryLikes.tsx'
import './PostSummaryRows.css'

/** The posts as rows: each title linking to its body, with its status tag, its author, its likes and its date. */
export function PostSummaryRows({ posts }: { posts: PostSummary[] }) {
  return (
    <ol className="post-summary-rows">
      {posts.map((post) => (
        <li key={post.id} className="post-summary-row">
          <a className="post-summary-row-link" href={contentPath(PostType.POST, readerSlug(post.slug))}>{post.title}</a>
          {statusLabelOf(post.status) !== null && <span className="post-summary-row-tag">{statusLabelOf(post.status)}</span>}
          {post.author !== null && <span className="post-summary-row-author" title={post.author}>{post.author}</span>}
          <span className="post-summary-row-likes"><PostSummaryLikes likes={post.likes} liked={post.liked} /></span>
          <time className="post-summary-row-date" dateTime={shownDateOf(post)}>{dayOf(shownDateOf(post))}</time>
        </li>
      ))}
    </ol>
  )
}
