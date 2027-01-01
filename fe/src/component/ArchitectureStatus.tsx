import type { StatusLabel } from '../model/decisionRules.ts'
import './ArchitectureStatus.css'

/** A status as a small rounded label: its text always shows, so the colour is never the only cue. */
export function ArchitectureStatus({ label, tone }: StatusLabel) {
  return <span className={`architecture-status architecture-status-${tone}`}>{label}</span>
}
