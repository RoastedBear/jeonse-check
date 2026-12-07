import { useNavigate } from 'react-router-dom'
import type { RiskyBuildingResponse } from '../api/types'
import { RiskBadge } from './RiskBadge'

interface Props {
  items: RiskyBuildingResponse[]
  showRegion?: boolean
}

export function RiskTable({ items, showRegion }: Props) {
  const navigate = useNavigate()
  if (items.length === 0) return <p className="text-gray-500 text-sm py-4">건물이 없습니다.</p>

  return (
    <table className="w-full text-sm border-collapse">
      <thead>
        <tr className="border-b bg-gray-50 text-left text-gray-600">
          <th className="px-3 py-2">건물명</th>
          {showRegion && <th className="px-3 py-2">주소</th>}
          <th className="px-3 py-2">면적</th>
          <th className="px-3 py-2">전세가율</th>
          <th className="px-3 py-2">등급</th>
        </tr>
      </thead>
      <tbody>
        {items.map((r, i) => (
          <tr
            key={`${r.buildingId}-${r.areaGroup}-${i}`}
            className="border-b hover:bg-blue-50 cursor-pointer"
            onClick={() => navigate(`/buildings/${r.buildingId}`)}
          >
            <td className="px-3 py-2 font-medium">{r.buildingName ?? '(이름 없음)'}</td>
            {showRegion && <td className="px-3 py-2 text-gray-500 text-xs">{r.address}</td>}
            <td className="px-3 py-2 text-gray-600">{r.areaLabel}</td>
            <td className="px-3 py-2 font-semibold">{Math.round(r.jeonseRatio)}%</td>
            <td className="px-3 py-2"><RiskBadge level={r.riskLevel} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
