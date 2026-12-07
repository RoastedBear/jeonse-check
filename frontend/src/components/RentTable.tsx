import { useState } from 'react'
import type { RentItemResponse } from '../api/types'
import { formatAmount } from '../utils/format'

interface Props { items: RentItemResponse[] }

export function RentTable({ items }: Props) {
  const [filter, setFilter] = useState<'ALL' | 'JEONSE' | 'MONTHLY'>('ALL')

  const filtered = items.filter((r) =>
    filter === 'JEONSE' ? r.monthlyRent === 0
    : filter === 'MONTHLY' ? r.monthlyRent > 0
    : true
  )

  return (
    <div>
      <div className="flex gap-2 mb-2">
        {(['ALL', 'JEONSE', 'MONTHLY'] as const).map((f) => (
          <button key={f} onClick={() => setFilter(f)}
            className={`px-3 py-1 text-xs rounded-full border ${filter === f ? 'bg-blue-500 text-white border-blue-500' : 'bg-white text-gray-600 border-gray-300'}`}>
            {f === 'ALL' ? '전체' : f === 'JEONSE' ? '전세' : '월세'}
          </button>
        ))}
      </div>
      {filtered.length === 0
        ? <p className="text-gray-400 text-sm py-2">거래 내역이 없습니다.</p>
        : (
          <table className="w-full text-sm border-collapse">
            <thead>
              <tr className="border-b bg-gray-50 text-left text-gray-600">
                <th className="px-3 py-2">계약일</th>
                <th className="px-3 py-2">면적</th>
                <th className="px-3 py-2">층</th>
                <th className="px-3 py-2">보증금</th>
                <th className="px-3 py-2">월세</th>
                <th className="px-3 py-2">구분</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((r) => (
                <tr key={r.id} className="border-b">
                  <td className="px-3 py-2">{r.dealDate}</td>
                  <td className="px-3 py-2">{r.exclusiveArea}㎡</td>
                  <td className="px-3 py-2">{r.floor > 0 ? `${r.floor}층` : '-'}</td>
                  <td className="px-3 py-2 font-medium">{formatAmount(r.deposit)}</td>
                  <td className="px-3 py-2">{r.monthlyRent > 0 ? formatAmount(r.monthlyRent) : '-'}</td>
                  <td className="px-3 py-2 text-gray-500">
                    {r.useRrRight ? '갱신(요구권)' : (r.contractType || '신규')}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
    </div>
  )
}
