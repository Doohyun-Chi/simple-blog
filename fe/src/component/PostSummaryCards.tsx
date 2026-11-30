import { IconArticle } from '@tabler/icons-react'
import { Card, Icon } from 'design-system'
import { dayOf, type PostSummary, PostType, readerSlug, shownDateOf, statusLabelOf } from '../model/Post.ts'
import type { ReactNode } from 'react'
import { contentPath } from '../model/route.ts'
import { PostSummaryLikes } from './PostSummaryLikes.tsx'
import './PostSummaryCards.css'

const EXCERPT_LINES = 3

/** The meta line of a card: its status when it is not published, its author when there is one, its date, then its likes. */
function metaOf(post: PostSummary): ReactNode {
  const text = [statusLabelOf(post.status), post.author, dayOf(shownDateOf(post))].filter((part) => part !== null).join(' · ')
  return <>{text} · <PostSummaryLikes likes={post.likes} liked={post.liked} /></>
}

/** The posts as cards, two to a row: the first image of the post, its title, its author, date and likes, and the start of its text. */
export function PostSummaryCards({ posts }: { posts: PostSummary[] }) {
  return (
    <ol className="post-summary-cards">
      {posts.map((post) => (
        <Card key={post.id} as="li" className="post-summary-card" title={post.title} titleAs="h3" mediaWidth="8em"
          href={contentPath(PostType.POST, readerSlug(post.slug))} meta={metaOf(post)} lines={EXCERPT_LINES}
          {...(post.thumbnail === undefined
            ? { media: <Icon className="post-summary-card-none" icon={IconArticle} size="3em" /> }
            : { image: { src: post.thumbnail, alt: '' } })}>
          {post.excerpt}
        </Card>
      ))}
    </ol>
  )
}
