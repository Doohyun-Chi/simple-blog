import { IconArrowBackUp } from '@tabler/icons-react'

/** 원본 글 보기: where 편집하기 is while a past version is shown; it brings back the post as it is. */
export function OriginalPostLink({ href, onShow }: { href: string; onShow: () => void }) {
  return (
    <a className="post-article-edit" href={href} onClick={(event) => { event.preventDefault(); onShow() }}>
      <IconArrowBackUp size="1.1em" aria-hidden="true" />
      <span className="post-article-meta-label">원본 글 보기</span>
    </a>
  )
}
