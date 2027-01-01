import { type FC, useEffect } from 'react'
import type { CommentLocation } from '../model/Comment.ts'
import { locateComment } from '../model/commentApi.ts'
import { PostType } from '../model/Post.ts'
import { contentPath } from '../model/routePath.ts'
import { useRemote } from '../model/useRemote.ts'
import { StatusMessage } from './StatusMessage.tsx'

/** Where a comment link leads: the post's page, opened at the thread of the comment. */
function threadPathOf(location: CommentLocation): string {
  return `${contentPath(PostType.POST, location.postSlug)}?comment=${location.threadId}`
}

/** The page of a comment link (/comment/{key}): it asks the backend for the post and the thread, then opens them. */
export const CommentLinkPage: FC<{ anchorKey: string }> = ({ anchorKey }) => {
  const remote = useRemote(`comment-link:${anchorKey}`, (signal) => locateComment(anchorKey, signal))
  useEffect(() => {
    if (remote.state === 'loaded') {
      window.location.replace(threadPathOf(remote.value))
    }
  }, [remote])
  if (remote.state === 'failed') {
    return <StatusMessage>이 댓글을 찾지 못했거나 볼 권한이 없습니다.</StatusMessage>
  }
  return <StatusMessage>댓글로 이동하는 중…</StatusMessage>
}
