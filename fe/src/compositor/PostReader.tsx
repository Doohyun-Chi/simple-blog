import { useRef } from 'react'
import { BookmarkStar } from '../component/BookmarkStar.tsx'
import { CommentComposer } from '../component/CommentComposer.tsx'
import { CommentSection } from '../component/CommentSection.tsx'
import { LikeButton } from '../component/LikeButton.tsx'
import { OriginalPostLink } from '../component/OriginalPostLink.tsx'
import { PostArticle } from '../component/PostArticle.tsx'
import { PostIntegrationLine } from '../component/PostIntegrationLine.tsx'
import { PostHistoryButton } from '../component/PostHistoryButton.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { isLikable, isShareable, type PostBody, PostType } from '../model/Post.ts'
import { pastPostOf } from '../model/PostHistory.ts'
import { LikePlacement } from '../model/PostLike.ts'
import { contentPath, editPath, writeFromTemplatePath } from '../model/routePath.ts'
import { shareUrl } from '../model/share.ts'
import { useCommentReading } from '../model/useCommentReading.ts'
import { useDocumentTitle } from '../model/useDocumentTitle.ts'
import { usePostBody } from '../model/usePostBody.ts'
import { usePostLike } from '../model/usePostLike.ts'
import { useShownVersion } from '../model/useShownVersion.ts'

interface PostReaderProps {
  slug: string
  /** The user's main title, which ends the web page title. */
  siteName: string
  /** Whether the visitor is signed in, which the star under the title needs. */
  signedIn: boolean
}

/**
 * A loaded post, with its two like boxes when it can be liked: both show one state, so a press in either shows in both. A past
 * version picked in the history takes the post's place with the history icon and 원본 글 보기 only, the popup staying open.
 */
function LoadedPost({ post, slug, signedIn }: { post: PostBody; slug: string; signedIn: boolean }) {
  const bodyRef = useRef<HTMLDivElement>(null)
  useCommentReading(slug, post.version, post.canEdit, signedIn)
  const likable = isLikable(post)
  const likes = usePostLike(slug, likable)
  const past = useShownVersion(slug)
  const history = (
    <PostHistoryButton slug={slug} shown={past.shown?.version ?? null} failed={past.failed} onShow={(version) => void past.show(version)} />
  )
  if (past.shown !== null) {
    const original = <OriginalPostLink href={contentPath(post.type, slug)} onShow={past.back} />
    return <PostArticle post={pastPostOf(post, past.shown)} history={history} original={original} />
  }
  const likeBox = (placement: LikePlacement) => (likable ? <LikeButton control={likes} placement={placement} /> : undefined)
  return (
    <>
      <div ref={bodyRef}>
        <PostArticle
          post={post}
          discussion={signedIn ? <CommentSection slug={slug} bodyRef={bodyRef} content={post.content} /> : undefined}
          editHref={post.canEditBody ? editPath(slug) : undefined}
          shareHref={isShareable(post) ? shareUrl(slug) : undefined}
          slug={slug}
          history={history}
          bookmark={<BookmarkStar key={slug} slug={slug} bookmarkId={post.bookmarkId} />}
          writeFromHref={signedIn && post.type === PostType.TEMPLATE ? writeFromTemplatePath(slug) : undefined}
          like={likeBox(LikePlacement.META)}
          likeAtEnd={likeBox(LikePlacement.END)}
          integrations={<PostIntegrationLine post={post} slug={slug} />}
        />
      </div>
      {signedIn && <CommentComposer bodyRef={bodyRef} />}
    </>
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
