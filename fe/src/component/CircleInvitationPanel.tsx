import { Button, buttonClassName, Text } from 'design-system'
import { type CircleInvitationView, CircleInvitationState, expiryTextOf } from '../model/CircleInvitation.ts'
import { circlePathOf } from '../model/routePath.ts'
import { StatusMessage } from './StatusMessage.tsx'
import './CircleInvitationPanel.css'

interface ActionProps {
  view: CircleInvitationView
  /** Whether the session is known, so that a press can tell a signed-in visitor from an anonymous one. */
  ready: boolean
  joining: boolean
  onJoin: () => void
  onSwitchAccount: () => void
}

/** The one action the requester's state allows: join, open the circle, or sign in with the invited account. */
function ActionOf({ view, ready, joining, onJoin, onSwitchAccount }: ActionProps) {
  switch (view.viewerState) {
    case CircleInvitationState.OPEN:
      return (
        <Button variant="primary" className="circle-invitation-action" disabled={!ready || joining} onClick={onJoin}>참여하기</Button>
      )
    case CircleInvitationState.MEMBER:
      return view.circleSlug === undefined ? null : (
        <a className={`${buttonClassName({ variant: 'primary' })} circle-invitation-action`} href={circlePathOf(view.circleSlug)}>써클 열기</a>
      )
    case CircleInvitationState.WRONG_ACCOUNT:
      return (
        <>
          <StatusMessage>이 초대는 다른 계정의 이메일로 보내졌습니다.</StatusMessage>
          <Button variant="primary" className="circle-invitation-action" onClick={onSwitchAccount}>다른 계정으로 로그인</Button>
        </>
      )
  }
}

interface CircleInvitationPanelProps extends ActionProps {
  joinFailure: string | null
}

/** The invitation: the circle, its description when there is one, who invited, until when, and the action of the state. */
export function CircleInvitationPanel({ view, ready, joining, joinFailure, onJoin, onSwitchAccount }: CircleInvitationPanelProps) {
  return (
    <>
      <Text variant="heading">{view.circleName}</Text>
      {view.circleDescription !== undefined && (
        <Text variant="small" tone="tertiary" className="circle-invitation-description">{view.circleDescription}</Text>
      )}
      <Text variant="small">
        {view.inviterNick}님이 초대했습니다.
        <br />
        만료: {expiryTextOf(view.expiresDate)}
      </Text>
      <ActionOf view={view} ready={ready} joining={joining} onJoin={onJoin} onSwitchAccount={onSwitchAccount} />
      {joinFailure !== null && <StatusMessage>{joinFailure}</StatusMessage>}
    </>
  )
}

/** A failed look at the invitation: the reason, and for a gone invitation, where to get a new one. */
export function CircleInvitationFailure({ message, gone }: { message: string; gone: boolean }) {
  return (
    <>
      <Text variant="heading">초대를 열지 못했습니다</Text>
      <StatusMessage>{message}</StatusMessage>
      {gone && <Text variant="small" tone="tertiary">초대한 사람에게 새 초대를 요청해 주세요.</Text>}
    </>
  )
}
