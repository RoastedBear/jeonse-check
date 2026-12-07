import { useNavigate } from 'react-router-dom'
import type { RegionSummaryResponse } from '../api/types'
import { RISK_COLOR } from '../utils/format'

interface Props { region: RegionSummaryResponse }

export function RegionCard({ region }: Props) {
  const navigate = useNavigate()
  const ratio = region.avgRatio

  const level = ratio == null ? 'UNKNOWN'
    : ratio >= 80 ? 'DANGER'
    : ratio >= 70 ? 'CAUTION'
    : ratio >= 60 ? 'NORMAL'
    : 'SAFE'

  const c = RISK_COLOR[level]

  return (
    <div
      onClick={() => navigate(`/regions/${region.lawdCd}`)}
      className={`p-4 rounded-lg border cursor-pointer hover:shadow-md transition-shadow ${c.bg} ${c.border}`}
    >
      <p className={`font-semibold text-sm ${c.text}`}>{region.sggName}</p>
      <p className={`text-2xl font-bold mt-1 ${c.text}`}>
        {ratio != null ? `${Math.round(ratio)}%` : '-'}
      </p>
      <p className="text-xs text-gray-500 mt-1">위험 {region.riskyCount}건</p>
    </div>
  )
}
