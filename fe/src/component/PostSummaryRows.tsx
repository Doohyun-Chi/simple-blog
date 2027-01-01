import { Fragment, type ReactNode } from 'react'
import { dayOf, isLikableStatus, type PostSummary, PostType, readerSlug, shownDateOf, statusLabelOf } from '../model/Post.ts'
import { contentPath } from '../model/routePath.ts'
import { PostSummaryAd } from './PostSummaryAd.tsx'
import { PostSummaryLikes } from './PostSummaryLikes.tsx'
import './PostSummaryRows.css'

/** The posts as rows: each title linking to its body, with its status tag, its author, its likes and its date. */
export function PostSummaryRows({ posts, feedAd }: { posts: PostSummary[]; feedAd?: ReactNode }) {
  return (
    <ol className="post-summary-rows">
      {posts.map((post, index) => (
        <Fragment key={post.id}>
          <PostSummaryAd ad={feedAd} index={index} />
          <li className="post-summary-row">
            <a className="post-summary-row-link" href={contentPath(PostType.POST, readerSlug(post.slug))}>{post.title}</a>
            {statusLabelOf(post.status) !== null && <span className="post-summary-row-tag">{statusLabelOf(post.status)}</span>}
            {post.author !== null && <span className="post-summary-row-author" title={post.author}>{post.author}</span>}
            <span className="post-summary-row-likes"><PostSummaryLikes slug={readerSlug(post.slug)} likes={post.likes} liked={post.liked}
              pressable={isLikableStatus(post.status)} /></span>
            <time className="post-summary-row-date" dateTime={shownDateOf(post)}>{dayOf(shownDateOf(post))}</time>
          </li>
        </Fragment>
      ))}
    </ol>
  )
}
