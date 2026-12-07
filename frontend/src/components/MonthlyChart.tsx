import {
  LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts'
import type { MonthDto } from '../api/types'
import { formatAmount } from '../utils/format'

interface Props { months: MonthDto[] }

export function MonthlyChart({ months }: Props) {
  const data = months.map((m) => ({
    ym: m.ym.slice(2),
    매매평균: m.saleAvg,
    전세평균: m.jeonseAvg,
  }))

  return (
    <ResponsiveContainer width="100%" height={260}>
      <LineChart data={data} margin={{ top: 10, right: 20, left: 10, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
        <XAxis dataKey="ym" tick={{ fontSize: 11 }} />
        <YAxis tickFormatter={(v) => `${(v / 10000).toFixed(0)}억`} tick={{ fontSize: 11 }} width={45} />
        <Tooltip formatter={(v) => (v != null ? formatAmount(v as number) : '-')} />
        <Legend />
        <Line type="monotone" dataKey="매매평균" stroke="#3b82f6" dot={false} connectNulls={false} strokeWidth={2} />
        <Line type="monotone" dataKey="전세평균" stroke="#f97316" dot={false} connectNulls={false} strokeWidth={2} />
      </LineChart>
    </ResponsiveContainer>
  )
}
