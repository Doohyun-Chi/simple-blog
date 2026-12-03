import { likePost, postLike, unlikePost } from './likeApi.ts'
import { LIKE_POLL_ATTEMPTS, LIKE_POLL_INTERVAL_MILLIS, type PostLike } from './PostLike.ts'

function delay(millis: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, millis))
}

/** The likes once the request with the key is applied, checked LIKE_POLL_ATTEMPTS times; null when it is not by then. */
async function appliedLike(slug: string, issuedKey: string): Promise<PostLike | null> {
  for (let attempt = 0; attempt < LIKE_POLL_ATTEMPTS; attempt++) {
    await delay(LIKE_POLL_INTERVAL_MILLIS)
    const like = await postLike(slug, issuedKey)
    if (like.applied === true) {
      return like
    }
  }
  return null
}

/** Likes the post, or cancels the like when `liked`, and answers the likes once it is applied; null when it is not within the polls. */
export async function switchLike(slug: string, liked: boolean): Promise<PostLike | null> {
  const { issuedKey } = await (liked ? unlikePost(slug) : likePost(slug))
  return appliedLike(slug, issuedKey)
}

/** Likes the post for the visitor unless they like it already, as a pressed like that waited for the sign-in. */
export async function ensureLiked(slug: string): Promise<void> {
  if (!(await postLike(slug)).liked) {
    await switchLike(slug, false)
  }
}
