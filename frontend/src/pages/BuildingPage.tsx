import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import { RiskBadge } from '../components/RiskBadge'
import { MonthlyChart } from '../components/MonthlyChart'
import { TradeTable } from '../components/TradeTable'
import { RentTable } from '../components/RentTable'
import { formatAmount } from '../utils/format'
import type { StatDto } from '../api/types'

export function BuildingPage() {
  const { id } = useParams<{ id: string }>()
  const numId = Number(id)

  const { data, isLoading, isError } = useQuery({
    queryKey: ['building', id],
    queryFn: () => api.getBuilding(numId),
    enabled: !!id,
    staleTime: 10 * 60 * 1000,
  })

  const defaultStat = data?.stats.reduce<StatDto | null>(
    (best, s) => (!best || s.saleCount + s.jeonseCount > best.saleCount + best.jeonseCount) ? s : best,
    null
  )
  const [selectedGroup, setSelectedGroup] = useState<number | null>(null)
  const activeGroup = selectedGroup ?? defaultStat?.areaGroup ?? null

  const { data: monthly } = useQuery({
    queryKey: ['monthly', id, activeGroup],
    queryFn: () => api.getMonthly(numId, activeGroup!),
    enabled: !!activeGroup,
    staleTime: 10 * 60 * 1000,
  })

  const { data: trades } = useQuery({
    queryKey: ['trades', id, activeGroup],
    queryFn: () => api.getTrades(numId, { areaGroup: activeGroup ?? undefined, includeCancelled: true, page: 0, size: 50 }),
    enabled: !!id,
    staleTime: 10 * 60 * 1000,
  })

  const { data: rents } = useQuery({
    queryKey: ['rents', id, activeGroup],
    queryFn: () => api.getRents(numId, { areaGroup: activeGroup ?? undefined, page: 0, size: 50 }),
    enabled: !!id,
    staleTime: 10 * 60 * 1000,
  })

  if (isLoading) return <div className="max-w-5xl mx-auto px-4 py-8 text-gray-400">불러오는 중...</div>
  if (isError || !data) return <div className="max-w-5xl mx-auto px-4 py-8 text-red-500">건물 정보를 불러오지 못했습니다.</div>

  const activeStat = data.stats.find((s) => s.areaGroup === activeGroup) ?? null

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      {/* 상단 */}
      <a href="/" className="text-blue-500 text-sm hover:underline">← 메인</a>
      <h1 className="text-2xl font-bold mt-2">{data.name ?? '(이름 없음)'}</h1>
      <p className="text-gray-500 text-sm mt-1">
        {data.address}{data.buildYear ? ` · 건축 ${data.buildYear}년` : ''}
      </p>

      {/* 면적 탭 */}
      {data.stats.length > 0 && (
        <div className="flex gap-2 mt-6 flex-wrap">
          {data.stats.map((s) => (
            <button
              key={s.areaGroup}
              onClick={() => setSelectedGroup(s.areaGroup)}
              className={`px-4 py-1.5 rounded-full text-sm border transition-colors ${
                activeGroup === s.areaGroup
                  ? 'bg-blue-500 text-white border-blue-500'
                  : 'bg-white text-gray-600 border-gray-300 hover:border-blue-400'
              }`}
            >
              {s.areaLabel}
            </button>
          ))}
        </div>
      )}

      {/* 핵심 한 줄 */}
      {activeStat && (
        <div className="mt-5 p-4 bg-white rounded-xl border shadow-sm">
          <div className="flex items-center gap-3 flex-wrap">
            <span className="text-3xl font-bold">
              {activeStat.jeonseRatio != null ? `${Math.round(activeStat.jeonseRatio)}%` : '-'}
            </span>
            <RiskBadge level={activeStat.riskLevel} />
            <span className="text-sm text-gray-500">
              {activeStat.areaLabel}
              {' · '}매매 {activeStat.saleCount}건 ({formatAmount(activeStat.saleAvg)})
              {' · '}전세 {activeStat.jeonseCount}건 ({formatAmount(activeStat.jeonseAvg)})
            </span>
          </div>
          {activeStat.riskLevel === 'UNKNOWN' && (
            <p className="mt-2 text-sm text-gray-500">
              {activeStat.saleCount === 0 && activeStat.jeonseCount === 0
                ? '매매·전세 거래 모두 부족합니다.'
                : activeStat.saleCount === 0
                ? '매매 거래가 없어 전세가율을 계산할 수 없습니다.'
                : '전세 거래가 없어 전세가율을 계산할 수 없습니다.'}
            </p>
          )}
        </div>
      )}

      {data.stats.length === 0 && (
        <p className="mt-6 text-gray-500">통계 데이터가 없습니다. 수집 후 다시 확인해주세요.</p>
      )}

      {/* 월별 차트 */}
      {monthly && (
        <section className="mt-8">
          <h2 className="text-base font-semibold mb-3">월별 매매·전세 추이</h2>
          <MonthlyChart months={monthly.months} />
        </section>
      )}

      {/* 거래 내역 */}
      <section className="mt-8">
        <h2 className="text-base font-semibold mb-3">매매 내역</h2>
        <TradeTable items={trades?.content ?? []} />
      </section>

      <section className="mt-6">
        <h2 className="text-base font-semibold mb-3">전월세 내역</h2>
        <RentTable items={rents?.content ?? []} />
      </section>

      {/* 안내 문구 */}
      <p className="mt-8 text-xs text-gray-400 leading-relaxed">
        같은 건물·같은 면적대의 최근 12개월 평균으로 낸 추정치이며 호실별 가격이 아닙니다.
        등급은 서비스 자체 기준입니다. 계약 전 등기부등본과 선순위 채권을 꼭 확인하세요.
        {data.calculatedAt && ` · 기준일 ${data.calculatedAt}`}
      </p>
    </div>
  )
}
