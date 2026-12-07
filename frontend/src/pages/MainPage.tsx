import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import { SearchBox } from '../components/SearchBox'
import { RegionCard } from '../components/RegionCard'
import { RiskTable } from '../components/RiskTable'

export function MainPage() {
  const { data: regions, isLoading: regLoading, isError: regError } =
    useQuery({ queryKey: ['regions'], queryFn: api.getRegions, staleTime: 10 * 60 * 1000 })

  const { data: riskyPage, isLoading: riskLoading, isError: riskError } =
    useQuery({
      queryKey: ['risky', 'all', 70, 0, 10],
      queryFn: () => api.getRiskyBuildings({ minRatio: 70, page: 0, size: 10 }),
      staleTime: 10 * 60 * 1000,
    })

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <h1 className="text-3xl font-bold text-gray-900 mb-2">오피스텔 전세가율 조회</h1>
      <p className="text-gray-500 mb-6">서울 오피스텔의 전세가율과 깡통전세 위험을 확인하세요.</p>

      <SearchBox />

      {/* 구별 카드 */}
      <section className="mt-10">
        <h2 className="text-lg font-semibold mb-4">서울 구별 평균 전세가율</h2>
        {regLoading && <p className="text-gray-400">불러오는 중...</p>}
        {regError && <p className="text-red-500">지역 정보를 불러오지 못했습니다.</p>}
        {regions && (
          <div className="grid grid-cols-5 gap-3">
            {regions.map((r) => <RegionCard key={r.lawdCd} region={r} />)}
          </div>
        )}
      </section>

      {/* 위험 건물 TOP 10 */}
      <section className="mt-10">
        <h2 className="text-lg font-semibold mb-4">위험 건물 TOP 10</h2>
        {riskLoading && <p className="text-gray-400">불러오는 중...</p>}
        {riskError && <p className="text-red-500">위험 건물 목록을 불러오지 못했습니다.</p>}
        {riskyPage && <RiskTable items={riskyPage.content} showRegion />}
      </section>
    </div>
  )
}
