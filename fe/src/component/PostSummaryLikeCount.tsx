import './PostSummaryLikes.css'

/** The likes of a post as a count only, for a list where the visitor cannot press a heart on the post. */
export function PostSummaryLikeCount({ likes }: { likes: number }) {
  return <span className="post-summary-likes">좋아요 {likes}개</span>
}
