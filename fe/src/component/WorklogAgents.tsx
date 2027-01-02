import { useState } from 'react'
import { IconChevronDown, IconChevronRight } from '@tabler/icons-react'
import type { WorklogAgent } from '../model/worklog.ts'
import { countTextOf, durationTextOf, tokenTextOf } from '../model/worklogFormat.ts'
import { sumOf, usageTotalsOf, type UsageTotals } from '../model/worklogUsage.ts'
import './WorklogAgents.css'

interface WorklogAgentsProps {
  agents: WorklogAgent[]
}

/** The agents of a worklog with their time and tokens. Agents work at once, so the total row leaves the active time empty. */
export function WorklogAgents({ agents }: WorklogAgentsProps) {
  if (agents.length === 0) {
    return null
  }
  const totals = sumOf(agents.map((agent) => usageTotalsOf(agent.usage)))
  return (
    <section className="worklog-section">
      <h3 className="worklog-section-title">에이전트와 토큰</h3>
      <table className="worklog-agents">
        <WorklogAgentsHead />
        <tbody>
          {agents.map((agent) => <WorklogAgentRow key={agent.agentName} agent={agent} />)}
          {agents.length > 1 && <WorklogAgentsTotal totals={totals} />}
        </tbody>
      </table>
    </section>
  )
}

/** The column titles of the agents table; the first one is for the agent's name, which the screen reader names. */
function WorklogAgentsHead() {
  return (
    <thead>
      <tr>
        <th scope="col"><span className="worklog-sr-only">에이전트</span></th>
        <th scope="col">활동 시간</th>
        <th scope="col">호출</th>
        <th scope="col">출력</th>
        <th scope="col">캐시 읽기</th>
        <th scope="col">캐시 쓰기</th>
        <th scope="col">입력</th>
      </tr>
    </thead>
  )
}

interface WorklogAgentsTotalProps {
  totals: UsageTotals
}

/** The total of all agents; its active time is left empty. */
function WorklogAgentsTotal({ totals }: WorklogAgentsTotalProps) {
  return (
    <tr className="worklog-total-row">
      <th scope="row">합계</th>
      <td data-label="활동 시간" />
      <UsageCells totals={totals} full={false} />
    </tr>
  )
}

interface UsageCellsProps {
  totals: UsageTotals
  /** Whether the tokens are written in full; the calls always are. */
  full: boolean
}

/** The calls and tokens of a row as cells, the tokens shortened unless `full`. */
function UsageCells({ totals, full }: UsageCellsProps) {
  const tokens = (value: number) => (full ? countTextOf(value) : tokenTextOf(value))
  return (
    <>
      <td data-label="호출">{countTextOf(totals.callCount)}</td>
      <td data-label="출력">{tokens(totals.outputTokens)}</td>
      <td data-label="캐시 읽기">{tokens(totals.cacheReadTokens)}</td>
      <td data-label="캐시 쓰기">{tokens(totals.cacheWriteTokens)}</td>
      <td data-label="입력">{tokens(totals.uncachedInputTokens)}</td>
    </>
  )
}

interface WorklogAgentNameProps {
  agent: WorklogAgent
  open: boolean
  onToggle: () => void
}

/** The name of an agent, which opens its rows per model. */
function WorklogAgentName({ agent, open, onToggle }: WorklogAgentNameProps) {
  return (
    <th scope="row">
      <button type="button" className="worklog-agent-toggle" aria-expanded={open} onClick={onToggle}>
        {open ? <IconChevronDown size="1em" aria-hidden="true" /> : <IconChevronRight size="1em" aria-hidden="true" />}
        {agent.agentName}
      </button>
    </th>
  )
}

interface WorklogAgentRowProps {
  agent: WorklogAgent
}

/** One agent: its row shows all its models added up; a click opens a row per model with the full values. */
function WorklogAgentRow({ agent }: WorklogAgentRowProps) {
  const [open, updateOpen] = useState(false)
  return (
    <>
      <tr>
        <WorklogAgentName agent={agent} open={open} onToggle={() => updateOpen(!open)} />
        <td data-label="활동 시간">{durationTextOf(agent.activeSeconds)}</td>
        <UsageCells totals={usageTotalsOf(agent.usage)} full={false} />
      </tr>
      {open && agent.usage.map((item) => (
        <tr key={item.model} className="worklog-model-row">
          <th scope="row">{item.model}</th>
          <td data-label="활동 시간" />
          <UsageCells totals={item} full />
        </tr>
      ))}
    </>
  )
}
