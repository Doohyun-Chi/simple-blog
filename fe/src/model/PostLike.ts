/** Mirrors `PostLike` in be/apispec.yaml: the likes of a post, and with an issued key whether that request is applied. */
export interface PostLike {
  count: number
  liked: boolean
  /** Only when the request asked about an issued key. */
  applied?: boolean
}

/** Mirrors `LikeReceipt` in be/apispec.yaml: the key issued for a queued like or unlike request. */
export interface LikeReceipt {
  issuedKey: string
}

/** Which heart a visitor sees: red for their own like, blue for the likes of others only, empty for none. */
export const HeartKind = { MINE: 'mine', OTHERS: 'others', NONE: 'none' } as const
export type HeartKind = (typeof HeartKind)[keyof typeof HeartKind]

/** The heart of the likes: the visitor's own like first, then anyone else's; a visitor who is not signed in has none of their own. */
export function heartOf(like: PostLike | null): HeartKind {
  if (like?.liked === true) {
    return HeartKind.MINE
  }
  return like !== null && like.count > 0 ? HeartKind.OTHERS : HeartKind.NONE
}

/** How often and how many times a queued request is checked, per the blog post architecture-for-social-features: 0.5 s, 3 times. */
export const LIKE_POLL_INTERVAL_MILLIS = 500
export const LIKE_POLL_ATTEMPTS = 3

/** Where a like box sits, per fe/DESIGN.md: at the right end of the date line, or under the end of the content. */
export const LikePlacement = { META: 'meta', END: 'end' } as const
export type LikePlacement = (typeof LikePlacement)[keyof typeof LikePlacement]
