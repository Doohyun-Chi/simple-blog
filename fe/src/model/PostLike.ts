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

/** How often and how many times a queued request is checked, per the blog post architecture-for-social-features: 0.5 s, 3 times. */
export const LIKE_POLL_INTERVAL_MILLIS = 500
export const LIKE_POLL_ATTEMPTS = 3
