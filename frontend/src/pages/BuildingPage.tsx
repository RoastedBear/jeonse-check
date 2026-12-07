import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import { RiskBadge } from '../components/RiskBadge'
import { formatAmount } from '../utils/format'

export function BuildingPage() {
  const { id } = useParams<{ id: string }>()
  const { data, isLoading, isError } = useQuery({
    queryKey: ['building', id],
    queryFn: () => api.getBuilding(Number(id)),
    enabled: !!id,
    staleTime: 10 * 60 * 1000,
  })

  if (isLoading) return <div className="max-w-5xl mx-auto px-4 py-8 text-gray-400">불러오는 중...</div>
  if (isError || !data) return <div className="max-w-5xl mx-auto px-4 py-8 text-red-500">건물 정보를 불러오지 못했습니다.</div>

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <a href="/" className="text-blue-500 text-sm hover:underline">← 메인</a>
      <h1 className="text-2xl font-bold mt-2">{data.name ?? '(이름 없음)'}</h1>
      <p className="text-gray-500 text-sm mt-1">{data.address}{data.buildYear ? ` · ${data.buildYear}년` : ''}</p>

      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {data.stats.map((s) => (
          <div key={s.areaGroup} className="border rounded-lg p-4 bg-white shadow-sm">
            <p className="text-sm text-gray-500 mb-1">{s.areaLabel}</p>
            <div className="flex items-center gap-2 mb-2">
              <span className="text-2xl font-bold">
                {s.jeonseRatio != null ? `${Math.round(s.jeonseRatio)}%` : '-'}
              </span>
              <RiskBadge level={s.riskLevel} />
            </div>
            <p className="text-xs text-gray-500">
              매매 {s.saleCount}건 ({formatAmount(s.saleAvg)}) · 전세 {s.jeonseCount}건 ({formatAmount(s.jeonseAvg)})
            </p>
          </div>
        ))}
      </div>

      {data.stats.length === 0 && (
        <p className="mt-6 text-gray-500">통계 데이터가 없습니다. 수집 후 다시 확인해주세요.</p>
      )}

      <p className="mt-6 text-xs text-gray-400">
        같은 건물·같은 면적대의 최근 12개월 평균으로 낸 추정치이며 호실별 가격이 아닙니다.
        등급은 서비스 자체 기준입니다. 계약 전 등기부등본과 선순위 채권을 꼭 확인하세요.
        {data.calculatedAt && ` · 기준일 ${data.calculatedAt}`}
      </p>
    </div>
  )
}
