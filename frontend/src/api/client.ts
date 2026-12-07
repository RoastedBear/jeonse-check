import type {
  BuildingDetailResponse,
  BuildingSearchResponse,
  MonthlyResponse,
  PageResponse,
  RegionBuildingResponse,
  RegionSummaryResponse,
  RentItemResponse,
  RiskyBuildingResponse,
  TradeItemResponse,
} from './types'

async function get<T>(path: string, params?: Record<string, string | number | boolean | undefined>): Promise<T> {
  const url = new URL(path, window.location.origin)
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null) url.searchParams.set(k, String(v))
    })
  }
  const res = await fetch(url.toString())
  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }))
    throw new Error(err.message ?? res.statusText)
  }
  return res.json()
}

export const api = {
  getRegions: () => get<RegionSummaryResponse[]>('/api/regions'),

  searchBuildings: (keyword: string, lawdCd?: string) =>
    get<BuildingSearchResponse[]>('/api/buildings/search', { keyword, lawdCd }),

  getRiskyBuildings: (params: { lawdCd?: string; minRatio?: number; page?: number; size?: number }) =>
    get<PageResponse<RiskyBuildingResponse>>('/api/buildings/risky', params),

  getRegionBuildings: (lawdCd: string, params: { riskLevel?: string; sort?: string; page?: number; size?: number }) =>
    get<PageResponse<RegionBuildingResponse>>(`/api/regions/${lawdCd}/buildings`, params),

  getBuilding: (id: number) => get<BuildingDetailResponse>(`/api/buildings/${id}`),

  getMonthly: (id: number, areaGroup: number) =>
    get<MonthlyResponse>(`/api/buildings/${id}/monthly`, { areaGroup }),

  getTrades: (id: number, params: { areaGroup?: number; includeCancelled?: boolean; page?: number; size?: number }) =>
    get<PageResponse<TradeItemResponse>>(`/api/buildings/${id}/trades`, params),

  getRents: (id: number, params: { areaGroup?: number; type?: string; page?: number; size?: number }) =>
    get<PageResponse<RentItemResponse>>(`/api/buildings/${id}/rents`, params),
}
