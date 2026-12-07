import type { RiskLevel } from '../api/types'
import { RISK_COLOR, RISK_LABEL } from '../utils/format'

interface Props {
  level: RiskLevel
  ratio?: number | null
}

export function RiskBadge({ level, ratio }: Props) {
  const c = RISK_COLOR[level]
  return (
    <span className={`inline-flex items-center gap-1 px-2 py-0.5 rounded text-xs font-medium border ${c.bg} ${c.text} ${c.border}`}>
      {RISK_LABEL[level]}
      {ratio != null && level !== 'UNKNOWN' && <span>{Math.round(ratio)}%</span>}
    </span>
  )
}
