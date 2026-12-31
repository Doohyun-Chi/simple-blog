import './ChoiceRow.css'

interface ChoiceRowProps {
  /** The radio group the row belongs to, so one row of the group is chosen at a time. */
  group: string
  /** The value the row stands for; null for the choice that has none, such as 빈 글 or 써클 없음. */
  value: string | null
  checked: boolean
  onChoose: (value: string | null) => void
  name: string
  /** Who wrote it, for a choice of someone else's: their name, or null when it is not known. Left out, no author shows. */
  author?: string | null
  purpose?: string | null
}

/** One choice of a list of radio buttons: its name, its author under someone else's, and its purpose; the chosen one is outlined. */
export function ChoiceRow({ group, value, checked, onChoose, name, author, purpose }: ChoiceRowProps) {
  return (
    <label className={checked ? 'choice-row choice-row-checked' : 'choice-row'}>
      <input type="radio" name={group} value={value ?? ''} checked={checked} onChange={() => onChoose(value)} />
      <span className="choice-row-text">
        <span className="choice-row-name">
          {name}
          {author !== undefined && <span className="choice-row-author">{author ?? '작성자 미상'}</span>}
        </span>
        {purpose && <span className="choice-row-purpose">{purpose}</span>}
      </span>
    </label>
  )
}
