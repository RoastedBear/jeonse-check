import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import { RiskBadge } from '../components/RiskBadge'
import type { RiskLevel } from '../api/types'

const RISK_LEVELS: Array<{ label: string; value: string }> = [
  { label: '전체', value: '' },
  { label: '위험', value: 'DANGER' },
  { label: '주의', value: 'CAUTION' },
  { label: '보통', value: 'NORMAL' },
  { label: '안전', value: 'SAFE' },
  { label: '거래부족', value: 'UNKNOWN' },
]

export function RegionPage() {
  const { lawdCd } = useParams<{ lawdCd: string }>()
  const [riskLevel, setRiskLevel] = useState('')
  const [sort, setSort] = useState('ratio')
  const [page, setPage] = useState(0)
  const size = 20

  const { data: regions } = useQuery({
    queryKey: ['regions'], queryFn: api.getRegions, staleTime: 10 * 60 * 1000,
  })
  const region = regions?.find((r) => r.lawdCd === lawdCd)

  const { data, isLoading, isError } = useQuery({
    queryKey: ['regionBuildings', lawdCd, riskLevel, sort, page],
    queryFn: () => api.getRegionBuildings(lawdCd!, {
      riskLevel: riskLevel || undefined, sort, page, size,
    }),
    enabled: !!lawdCd,
    staleTime: 10 * 60 * 1000,
  })

  const totalPages = data ? Math.ceil(data.totalElements / size) : 0

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <a href="/" className="text-blue-500 text-sm hover:underline">← 메인</a>
      <h1 className="text-2xl font-bold mt-2 mb-1">{region?.sggName ?? lawdCd}</h1>
      {region && (
        <p className="text-sm text-gray-500 mb-6">
          평균 전세가율 {region.avgRatio != null ? `${Math.round(region.avgRatio)}%` : '-'} · 위험 {region.riskyCount}건
        </p>
      )}

      {/* 필터 */}
      <div className="flex flex-wrap gap-2 mb-4 items-center">
        <span className="text-sm text-gray-600 mr-1">등급:</span>
        {RISK_LEVELS.map((l) => (
          <button
            key={l.value}
            onClick={() => { setRiskLevel(l.value); setPage(0) }}
            className={`px-3 py-1 rounded-full text-xs border transition-colors ${
              riskLevel === l.value
                ? 'bg-blue-500 text-white border-blue-500'
                : 'bg-white text-gray-600 border-gray-300 hover:border-blue-400'
            }`}
          >
            {l.label}
          </button>
        ))}
        <span className="ml-4 text-sm text-gray-600">정렬:</span>
        <select
          value={sort}
          onChange={(e) => { setSort(e.target.value); setPage(0) }}
          className="border border-gray-300 rounded px-2 py-1 text-sm"
        >
          <option value="ratio">전세가율 높은 순</option>
          <option value="name">이름 순</option>
        </select>
      </div>

      {/* 목록 */}
      {isLoading && <p className="text-gray-400 py-4">불러오는 중...</p>}
      {isError && <p className="text-red-500 py-4">건물 목록을 불러오지 못했습니다.</p>}
      {data && data.content.length === 0 && (
        <p className="text-gray-500 py-4">해당 조건의 건물이 없습니다.</p>
      )}
      {data && data.content.length > 0 && (
        <table className="w-full text-sm border-collapse">
          <thead>
            <tr className="border-b bg-gray-50 text-left text-gray-600">
              <th className="px-3 py-2">건물명</th>
              <th className="px-3 py-2">주소</th>
              <th className="px-3 py-2">전세가율</th>
              <th className="px-3 py-2">등급</th>
            </tr>
          </thead>
          <tbody>
            {data.content.map((b) => (
              <tr
                key={b.id}
                className="border-b hover:bg-blue-50 cursor-pointer"
                onClick={() => window.location.href = `/buildings/${b.id}`}
              >
                <td className="px-3 py-2 font-medium">{b.name ?? '(이름 없음)'}</td>
                <td className="px-3 py-2 text-gray-500 text-xs">{b.address}</td>
                <td className="px-3 py-2 font-semibold">
                  {b.maxRatio != null ? `${Math.round(b.maxRatio)}%` : '-'}
                </td>
                <td className="px-3 py-2">
                  {b.riskLevel ? <RiskBadge level={b.riskLevel as RiskLevel} /> : '-'}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {/* 페이지 */}
      {totalPages > 1 && (
        <div className="flex justify-center gap-2 mt-6">
          <button
            disabled={page === 0}
            onClick={() => setPage((p) => p - 1)}
            className="px-3 py-1 rounded border text-sm disabled:opacity-40"
          >이전</button>
          <span className="px-3 py-1 text-sm text-gray-600">{page + 1} / {totalPages}</span>
          <button
            disabled={page >= totalPages - 1}
            onClick={() => setPage((p) => p + 1)}
            className="px-3 py-1 rounded border text-sm disabled:opacity-40"
          >다음</button>
        </div>
      )}
    </div>
  )
}
