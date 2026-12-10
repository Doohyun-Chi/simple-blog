import type { Hashtag } from './Hashtag.ts'
import { listOfHashtags } from './hashtagApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** The tags of the tag cloud, loaded once while the cloud is open. */
export function useHashtags(): Remote<Hashtag[]> {
  return useRemote('hashtags', (signal) => listOfHashtags(signal))
}
