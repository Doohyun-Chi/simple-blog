interface TemplatePatternHintProps {
  /** Whether `{author}` may be used: in a title pattern and the hash tags, not in a slug pattern. */
  withAuthor: boolean
}

const DATE_PLACEHOLDERS = '{yyyy} 연, {mm} 월, {dd} 일, {ww} ISO 주차'

/** The text under a pattern field that lists the placeholders it may hold, per fe/DESIGN.md. */
export function TemplatePatternHint({ withAuthor }: TemplatePatternHintProps) {
  return <>새 글을 시작하는 날(KST)로 채워집니다. {DATE_PLACEHOLDERS}{withAuthor ? ', {author} 글쓴이 닉네임' : ''}</>
}
