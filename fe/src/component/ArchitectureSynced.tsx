import type { DecisionIssue, DecisionSync } from '../model/Decision.ts'
import { kstDateTimeOf, needsSyncOf } from '../model/decisionRules.ts'
import { ArchitectureSectionLink } from './ArchitectureSectionLink.tsx'

interface ArchitectureSyncedProps {
  issue: DecisionIssue
  synced: DecisionSync
}

/** Where the document was updated with the decision: a position, not a step. It says so when the document has to change again. */
export function ArchitectureSynced({ issue, synced }: ArchitectureSyncedProps) {
  return (
    <p className="architecture-synced">
      문서에 현행화됨: <ArchitectureSectionLink anchor={synced.anchor} /> · v{synced.version} · {kstDateTimeOf(synced.syncedDate)}
      {needsSyncOf(issue, synced) && <span className="architecture-stale"> 다시 현행화해야 합니다.</span>}
    </p>
  )
}
