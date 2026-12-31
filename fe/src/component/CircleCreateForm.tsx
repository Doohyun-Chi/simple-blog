import { useState } from 'react'
import { Button, Field, Text, TextInput } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import { CIRCLE_DESC_MAX_LENGTH, CIRCLE_NAME_MAX_LENGTH } from '../model/Circle.ts'
import { circleFailureOf, createCircle } from '../model/circleApi.ts'
import './CircleCreateForm.css'

const SLUG_PATTERN = /^[A-Za-z0-9-]+$/
const SLUG_MAX_LENGTH = 200

interface CircleCreateFormProps {
  /** Called with the circle that was made; its Captain starts on its general screen. */
  onCreated: (circle: Circle) => void
}

/** Why the form cannot be sent yet, or null when the input is usable. The server checks again. */
function problemOf(slug: string, name: string, desc: string): string | null {
  if (!SLUG_PATTERN.test(slug) || slug.length > SLUG_MAX_LENGTH) {
    return 'slug는 영문, 숫자, -만 써서 200자 이내로 입력해 주세요.'
  }
  if (name.trim() === '' || name.length > CIRCLE_NAME_MAX_LENGTH) {
    return `이름은 1~${CIRCLE_NAME_MAX_LENGTH}자로 입력해 주세요.`
  }
  if (desc.length > CIRCLE_DESC_MAX_LENGTH) {
    return `설명은 ${CIRCLE_DESC_MAX_LENGTH}자 이내로 입력해 주세요.`
  }
  return null
}

/** The form for a new circle: slug, name, description and the co-editing default. Its creator becomes the Captain. */
export function CircleCreateForm({ onCreated }: CircleCreateFormProps) {
  const [slug, setSlug] = useState('')
  const [name, setName] = useState('')
  const [desc, setDesc] = useState('')
  const [allowCoedit, setAllowCoedit] = useState(false)
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState<string | null>(null)

  async function submit() {
    const problem = problemOf(slug, name, desc)
    if (problem !== null) {
      setFailure(problem)
      return
    }
    setBusy(true)
    setFailure(null)
    try {
      onCreated(await createCircle({ slug, name: name.trim(), desc: desc.trim() === '' ? null : desc, allowCoedit }))
    } catch (error) {
      setFailure(circleFailureOf(error))
      setBusy(false)
    }
  }

  return (
    <form className="circle-create" aria-label="새 써클" onSubmit={(event) => event.preventDefault()}>
      <Text variant="heading">새 써클</Text>
      <Field label="slug" hint="만든 뒤에는 바꿀 수 없습니다.">
        <TextInput name="circle-slug" value={slug} maxLength={SLUG_MAX_LENGTH} onChange={(event) => setSlug(event.target.value)} />
      </Field>
      <Field label="이름">
        <TextInput name="circle-name" value={name} maxLength={CIRCLE_NAME_MAX_LENGTH} onChange={(event) => setName(event.target.value)} />
      </Field>
      <Field label="소개와 목적">
        <textarea className="circle-create-desc" name="circle-desc" value={desc} maxLength={CIRCLE_DESC_MAX_LENGTH}
          onChange={(event) => setDesc(event.target.value)} />
      </Field>
      <label className="circle-create-coedit">
        <input type="checkbox" checked={allowCoedit} onChange={(event) => setAllowCoedit(event.target.checked)} />
        공동 편집을 기본으로 허용
      </label>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
      <div className="circle-create-actions">
        <Button variant="primary" disabled={busy} onClick={() => void submit()}>만들기</Button>
      </div>
    </form>
  )
}
