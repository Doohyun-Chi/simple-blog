import { Field, Text } from 'design-system'
import type { TocEntry } from '../model/useTableOfContents.ts'
import './HeadingPicker.css'

interface HeadingPickerProps {
  headings: TocEntry[]
  /** The text of the heading the link points to so far. */
  chosen: string | null
  onPick: (heading: string) => void
}

/** The headings of the body being written, indented by level as in the table of contents, to pick the one to link to. */
export function HeadingPicker({ headings, chosen, onPick }: HeadingPickerProps) {
  if (headings.length === 0) {
    return <Text variant="small" tone="tertiary">본문에 제목이 없습니다. 제목(h1~h4)을 먼저 만드세요.</Text>
  }
  return (
    <Field label="제목 고르기" hint={chosen === null ? '연결할 제목을 고르세요.' : `연결: ${chosen}`}>
      <ul className="heading-picker-list" aria-label="본문의 제목">
        {headings.map((each, index) => (
          <li key={index} className={`heading-picker-depth-${each.depth}`}>
            <button type="button" className="heading-picker-item" aria-pressed={each.text === chosen} title={each.text}
              onClick={() => onPick(each.text)}>{each.text}</button>
          </li>
        ))}
      </ul>
    </Field>
  )
}
