import { IconStar, IconStarFilled } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { useBookmarkToggle } from '../model/useBookmarkToggle.ts'
import './BookmarkStar.css'

interface BookmarkStarProps {
  /** The slug of the post as readers see it. */
  slug: string
  /** The visitor's bookmark of the post, or null when it is not bookmarked. */
  bookmarkId: number | null
}

/** The star under the title: filled when the post is bookmarked; pressing it adds or removes the bookmark, or asks a visitor who is not signed in to sign in. */
export function BookmarkStar({ slug, bookmarkId }: BookmarkStarProps) {
  const { bookmarked, busy, failed, toggle } = useBookmarkToggle(slug, bookmarkId)
  return (
    <>
      <IconButton className="bookmark-star" data-bookmarked={bookmarked} variant="ghost" size="sm" icon={bookmarked ? IconStarFilled : IconStar}
        label={bookmarked ? '책갈피 삭제' : '책갈피에 추가'} aria-pressed={bookmarked} disabled={busy} onClick={() => void toggle()} />
      {failed && <Text variant="small" tone="danger" role="alert">책갈피를 바꾸지 못했습니다.</Text>}
    </>
  )
}
