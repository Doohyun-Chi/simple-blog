import { BookmarkStar } from '../component/BookmarkStar.tsx'
import { LikeButton } from '../component/LikeButton.tsx'
import { PostArticle } from '../component/PostArticle.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { isLikable, isShareable, type PostBody, PostType } from '../model/Post.ts'
import { LikePlacement } from '../model/PostLike.ts'
import { editPath, writeFromTemplatePath } from '../model/route.ts'
import { shareUrl } from '../model/share.ts'
import { useDocumentTitle } from '../model/useDocumentTitle.ts'
import { usePostBody } from '../model/usePostBody.ts'
import { usePostLike } from '../model/usePostLike.ts'

interface PostReaderProps {
  slug: string
  /** The user's main title, which ends the web page title. */
  siteName: string
  /** Whether the visitor is signed in, which the star under the title needs. */
  signedIn: boolean
}

/** A loaded post, with its two like boxes when it can be liked: both show one state, so a press in either shows in both. */
function LoadedPost({ post, slug, signedIn }: { post: PostBody; slug: string; signedIn: boolean }) {
  const likable = isLikable(post)
  const likes = usePostLike(slug, likable)
  const likeBox = (placement: LikePlacement) => (likable ? <LikeButton control={likes} signedIn={signedIn} placement={placement} /> : undefined)
  return (
    <PostArticle
      post={post}
      editHref={post.canEdit ? editPath(slug) : undefined}
      shareHref={isShareable(post) ? shareUrl(slug) : undefined}
      slug={slug}
      bookmark={<BookmarkStar key={slug} slug={slug} bookmarkId={post.bookmarkId} signedIn={signedIn} />}
      writeFromHref={signedIn && post.type === PostType.TEMPLATE ? writeFromTemplatePath(slug) : undefined}
      like={likeBox(LikePlacement.META)}
      likeAtEnd={likeBox(LikePlacement.END)}
    />
  )
}

/**
 * The content area for /post/{slug}, /page/{slug} and /template/{slug}: loads the body and shows it. The 편집하기 link follows
 * its `canEdit`; the share buttons show for a published post or page only, as a draft and a template have no share page; a
 * template offers a signed-in visitor 이 템플릿으로 쓰기; the SLUG button shows for every post, drafts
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
      return <LoadedPost key={slug} post={post.value} slug={slug} signedIn={signedIn} />
  }
}
