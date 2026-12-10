import { HashTagCloud } from '../component/HashTagCloud.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { useHashtags } from '../model/useHashtags.ts'

/** The content area for /tags: loads the tags and shows them as a cloud. */
export function HashTagCloudPage() {
  const hashtags = useHashtags()
  switch (hashtags.state) {
    case 'loading':
      return <StatusMessage>불러오는 중…</StatusMessage>
    case 'failed':
      return <StatusMessage>태그를 불러오지 못했습니다.</StatusMessage>
    case 'loaded':
      return (
        <section>
          <h2>태그</h2>
          {hashtags.value.length === 0 ? <StatusMessage>태그가 없습니다.</StatusMessage> : <HashTagCloud hashtags={hashtags.value} />}
        </section>
      )
  }
}
