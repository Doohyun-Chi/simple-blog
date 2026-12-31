import { useState } from 'react'
import { Button, Field, Text, TextInput } from 'design-system'
import { ApiError } from '../model/apiClient.ts'
import { type CircleInvitation, CIRCLE_INVITE_MAX } from '../model/Circle.ts'
import { circleFailureOf, sendCircleInvitations } from '../model/circleApi.ts'
import { emailsTyped, expiryTextOf } from '../model/circleRules.ts'
import './CircleInviteBox.css'

const MAIL_FAILED_MESSAGE = '메일 발송에 실패했습니다. 다시 보내기를 누르면 같은 주소로 다시 보냅니다.'

/** A mail failure (503) asks for a resend; any other failure reads as the circle's failures do. */
function failureOf(error: unknown): string {
  return error instanceof ApiError && error.status === 503 ? MAIL_FAILED_MESSAGE : circleFailureOf(error)
}

interface CircleInviteBoxProps {
  slug: string
}

/** Sends invitation mails to the addresses typed, separated by commas, up to 20. Shows each address sent with its expiry. */
export function CircleInviteBox({ slug }: CircleInviteBoxProps) {
  const [text, setText] = useState('')
  const [sent, setSent] = useState<CircleInvitation[] | null>(null)
  const [failure, setFailure] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const emails = emailsTyped(text)
  const sendable = !busy && emails.length >= 1 && emails.length <= CIRCLE_INVITE_MAX

  async function send() {
    setBusy(true)
    setFailure(null)
    try {
      const list = await sendCircleInvitations(slug, emails)
      setSent(list.invitations)
      setText('')
    } catch (error) {
      setFailure(failureOf(error))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="circle-invite" aria-label="초대">
      <Text variant="label">초대</Text>
      <Field label="이메일" hint={`쉼표로 나누어 최대 ${CIRCLE_INVITE_MAX}개`}>
        <TextInput name="invite-emails" value={text} onChange={(event) => setText(event.target.value)} />
      </Field>
      <div className="circle-invite-actions">
        <Button disabled={!sendable} onClick={() => void send()}>{failure === MAIL_FAILED_MESSAGE ? '다시 보내기' : '보내기'}</Button>
      </div>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
      {sent !== null && (
        <ul className="circle-invite-sent">
          {sent.map((invitation) => (
            <li key={invitation.email}>
              <Text variant="small">{invitation.email} · 만료 {expiryTextOf(invitation.expiresDate)}</Text>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
