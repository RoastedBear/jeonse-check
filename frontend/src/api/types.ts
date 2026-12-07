export interface RegionSummaryResponse {
  lawdCd: string
  sggName: string
  avgRatio: number | null
  riskyCount: number
}

export interface BuildingSearchResponse {
  id: number
  name: string
  address: string
}

export interface RiskyBuildingResponse {
  buildingId: number
  buildingName: string
  address: string
  areaGroup: number
  areaLabel: string
  jeonseRatio: number
  riskLevel: RiskLevel
}

export interface RegionBuildingResponse {
  id: number
  name: string
  address: string
  maxRatio: number | null
  riskLevel: RiskLevel | null
}

export interface BuildingDetailResponse {
  id: number
  name: string
  address: string
  buildYear: number | null
  stats: StatDto[]
  calculatedAt: string | null
}

export interface StatDto {
  areaGroup: number
  areaLabel: string
  saleCount: number
  saleAvg: number | null
  jeonseCount: number
  jeonseAvg: number | null
  jeonseRatio: number | null
  riskLevel: RiskLevel
}

export interface MonthlyResponse {
  buildingId: number
  areaGroup: number
  months: MonthDto[]
}

export interface MonthDto {
  ym: string
  saleAvg: number | null
  saleCount: number
  jeonseAvg: number | null
  jeonseCount: number
}

export interface TradeItemResponse {
  id: number
  dealDate: string
  dealAmount: number
  exclusiveArea: number
  areaGroup: number
  floor: number
  dealingType: string | null
  cancelled: boolean
  cancelDate: string | null
}

export interface RentItemResponse {
  id: number
  dealDate: string
  deposit: number
  monthlyRent: number
  exclusiveArea: number
  areaGroup: number
  floor: number
  contractType: string | null
  useRrRight: boolean
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
}

export type RiskLevel = 'SAFE' | 'NORMAL' | 'CAUTION' | 'DANGER' | 'UNKNOWN'
