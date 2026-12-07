import type { RiskLevel } from '../api/types'

export function formatAmount(manwon: number | null | undefined): string {
  if (manwon == null) return '-'
  if (manwon >= 10000) {
    const eok = Math.floor(manwon / 10000)
    const rem = manwon % 10000
    return rem > 0 ? `${eok}억 ${rem.toLocaleString()}만` : `${eok}억`
  }
  return `${manwon.toLocaleString()}만`
}

export function areaLabel(areaGroup: number): string {
  const map: Record<number, string> = {
    20: '20㎡ 미만',
    30: '20~30㎡',
    40: '30~40㎡',
    60: '40~60㎡',
    999: '60㎡ 이상',
  }
  return map[areaGroup] ?? `${areaGroup}㎡`
}

export const RISK_LABEL: Record<RiskLevel, string> = {
  SAFE: '안전',
  NORMAL: '보통',
  CAUTION: '주의',
  DANGER: '위험',
  UNKNOWN: '거래부족',
}

export const RISK_COLOR: Record<RiskLevel, { bg: string; text: string; border: string }> = {
  SAFE:    { bg: 'bg-green-100',  text: 'text-green-800',  border: 'border-green-300' },
  NORMAL:  { bg: 'bg-gray-100',   text: 'text-gray-700',   border: 'border-gray-300' },
  CAUTION: { bg: 'bg-orange-100', text: 'text-orange-800', border: 'border-orange-300' },
  DANGER:  { bg: 'bg-red-100',    text: 'text-red-800',    border: 'border-red-300' },
  UNKNOWN: { bg: 'bg-gray-50',    text: 'text-gray-500',   border: 'border-gray-200' },
}
