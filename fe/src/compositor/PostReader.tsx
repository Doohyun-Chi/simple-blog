import { BookmarkStar } from '../component/BookmarkStar.tsx'
import { LikeButton } from '../component/LikeButton.tsx'
import { PostArticle } from '../component/PostArticle.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { isLikable, PostStatus } from '../model/Post.ts'
import { editPath } from '../model/route.ts'
import { shareUrl } from '../model/share.ts'
import { useDocumentTitle } from '../model/useDocumentTitle.ts'
import { usePostBody } from '../model/usePostBody.ts'

interface PostReaderProps {
  slug: string
  /** The user's main title, which ends the web page title. */
  siteName: string
  /** Whether the visitor is signed in, which the star under the title needs. */
  signedIn: boolean
}

/**
 * The content area for /post/{slug} and /page/{slug}: loads the body and shows it. The 편집하기 link follows its `canEdit`; the
 * share buttons show for a published post only, as a draft has no share page; the SLUG button shows for every post, drafts
 * included, as MCP reads them too. The web page title is `{post title} | {site name}`, the site name being the user's main title.
 */
export function PostReader({ slug, siteName, signedIn }: PostReaderProps) {
  const post = usePostBody(slug)
  useDocumentTitle(siteName, post.state === 'loaded' ? post.value.title : null)
  switch (post.state) {
    case 'loading':
      return <StatusMessage>불러오는 중…</StatusMessage>
    case 'failed':
      return <StatusMessage>글을 불러오지 못했습니다.</StatusMessage>
    case 'loaded':
      return (
        <PostArticle
          post={post.value}
          editHref={post.value.canEdit ? editPath(slug) : undefined}
          shareHref={post.value.status === PostStatus.PUBLISH ? shareUrl(slug) : undefined}
          slug={slug}
          bookmark={<BookmarkStar key={slug} slug={slug} bookmarkId={post.value.bookmarkId} signedIn={signedIn} />}
          like={isLikable(post.value) ? <LikeButton key={slug} slug={slug} signedIn={signedIn} /> : undefined}
        />
      )
  }
}
