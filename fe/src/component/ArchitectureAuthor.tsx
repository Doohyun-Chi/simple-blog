import { IconRobot, IconUser } from '@tabler/icons-react'
import { AuthorKind } from '../model/Comment.ts'

interface ArchitectureAuthorProps {
  kind: AuthorKind
  /** The name the author shows: a nick name, or an agent's name. */
  name: string
}

/** Who wrote a question or a decision: a person with the user icon, or an agent with the robot icon. */
export function ArchitectureAuthor({ kind, name }: ArchitectureAuthorProps) {
  const Icon = kind === AuthorKind.AGENT ? IconRobot : IconUser
  return (
    <span className="architecture-author">
      <Icon size="1em" aria-hidden="true" />
      {name}
    </span>
  )
}
