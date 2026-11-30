import { Field, Text, TextInput } from 'design-system'
import { useState } from 'react'
import { type PostSummary, readerSlug, shortDayOf, shownDateOf, statusLabelOf } from '../model/Post.ts'
import type { LinkedPost } from '../model/postLink.ts'
import { useLinkablePosts } from '../model/useLinkablePosts.ts'
import './LinkedPostPicker.css'

interface LinkedPostPickerProps {
  /** The post the link points to so far. */
  post: LinkedPost | null
  onPick: (post: PostSummary) => void
}

/** Searches the posts of this blog by title or content, and picks the one to link to. The newest are offered first. */
export function LinkedPostPicker({ post, onPick }: LinkedPostPickerProps) {
  const [typed, updateTyped] = useState('')
  return (
    <>
      <Field label="글 찾기" hint={<LinkedPostHint post={post} />}>
        <TextInput type="search" name="link-post-query" autoFocus placeholder="제목이나 내용으로 찾기" value={typed}
          onChange={(event) => updateTyped(event.target.value)} />
      </Field>
      <LinkablePosts typed={typed} chosenSlug={post?.slug ?? null} onPick={onPick} />
    </>
  )
}

/** Which post the link points to, by title, or by slug for a link that was already in the body. */
function LinkedPostHint({ post }: { post: LinkedPost | null }) {
  if (post === null) {
    return '연결할 글을 고르세요.'
  }
  return `연결: ${post.title ?? readerSlug(post.slug)}`
}

interface LinkablePostsProps {
  typed: string
  chosenSlug: string | null
  onPick: (post: PostSummary) => void
}

function LinkablePosts({ typed, chosenSlug, onPick }: LinkablePostsProps) {
  const posts = useLinkablePosts(typed)
  if (posts.state !== 'loaded') {
    return <Text variant="small" tone="tertiary">{posts.state === 'loading' ? '찾는 중…' : '글을 불러오지 못했습니다.'}</Text>
  }
  if (posts.value.length === 0) {
    return <Text variant="small" tone="tertiary">맞는 글이 없습니다.</Text>
  }
  return (
    <ul className="linked-post-list" aria-label="찾은 글">
      {posts.value.map((each) => (
        <li key={each.id}>
          <LinkablePost post={each} chosen={readerSlug(each.slug) === readerSlug(chosenSlug ?? '')} onPick={onPick} />
        </li>
      ))}
    </ul>
  )
}

function LinkablePost({ post, chosen, onPick }: { post: PostSummary; chosen: boolean; onPick: (post: PostSummary) => void }) {
  const status = statusLabelOf(post.status)
  return (
    <button type="button" className="linked-post" aria-pressed={chosen} onClick={() => onPick(post)}>
      <span className="linked-post-title">{post.title}</span>
      {status !== null && <span className="linked-post-status">{status}</span>}
      <time className="linked-post-date" dateTime={shownDateOf(post)}>{shortDayOf(shownDateOf(post))}</time>
    </button>
  )
}
