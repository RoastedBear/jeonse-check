import type { TradeItemResponse } from '../api/types'
import { formatAmount } from '../utils/format'

interface Props { items: TradeItemResponse[] }

export function TradeTable({ items }: Props) {
  if (items.length === 0) return <p className="text-gray-400 text-sm py-2">거래 내역이 없습니다.</p>
  return (
    <table className="w-full text-sm border-collapse">
      <thead>
        <tr className="border-b bg-gray-50 text-left text-gray-600">
          <th className="px-3 py-2">계약일</th>
          <th className="px-3 py-2">면적</th>
          <th className="px-3 py-2">층</th>
          <th className="px-3 py-2">거래금액</th>
          <th className="px-3 py-2">유형</th>
        </tr>
      </thead>
      <tbody>
        {items.map((t) => (
          <tr key={t.id} className={`border-b ${t.cancelled ? 'opacity-50' : ''}`}>
            <td className={`px-3 py-2 ${t.cancelled ? 'line-through text-gray-400' : ''}`}>{t.dealDate}</td>
            <td className="px-3 py-2">{t.exclusiveArea}㎡</td>
            <td className="px-3 py-2">{t.floor > 0 ? `${t.floor}층` : '-'}</td>
            <td className="px-3 py-2 font-medium">{formatAmount(t.dealAmount)}</td>
            <td className="px-3 py-2 text-gray-500">
              {t.cancelled ? <span className="text-red-400">해제</span> : (t.dealingType ?? '-')}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
