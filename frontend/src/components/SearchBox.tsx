import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export function SearchBox() {
  const [input, setInput] = useState('')
  const [keyword, setKeyword] = useState('')
  const [open, setOpen] = useState(false)
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null)
  const navigate = useNavigate()

  useEffect(() => {
    if (timer.current) clearTimeout(timer.current)
    timer.current = setTimeout(() => {
      setKeyword(input.trim().length >= 2 ? input.trim() : '')
    }, 300)
  }, [input])

  const { data = [] } = useQuery({
    queryKey: ['search', keyword],
    queryFn: () => api.searchBuildings(keyword),
    enabled: keyword.length >= 2,
    staleTime: 10 * 60 * 1000,
  })

  return (
    <div className="relative w-full max-w-xl mx-auto">
      <input
        className="w-full border border-gray-300 rounded-lg px-4 py-3 text-base shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
        placeholder="건물명, 법정동, 지번으로 검색"
        value={input}
        onChange={(e) => { setInput(e.target.value); setOpen(true) }}
        onBlur={() => setTimeout(() => setOpen(false), 150)}
        onFocus={() => setOpen(true)}
      />
      {open && data.length > 0 && (
        <ul className="absolute z-10 w-full mt-1 bg-white border border-gray-200 rounded-lg shadow-lg max-h-64 overflow-y-auto">
          {data.map((b) => (
            <li
              key={b.id}
              className="px-4 py-2 hover:bg-blue-50 cursor-pointer"
              onMouseDown={() => navigate(`/buildings/${b.id}`)}
            >
              <p className="font-medium text-sm">{b.name ?? '(이름 없음)'}</p>
              <p className="text-xs text-gray-500">{b.address}</p>
            </li>
          ))}
        </ul>
      )}
      {open && keyword.length >= 2 && data.length === 0 && (
        <div className="absolute z-10 w-full mt-1 bg-white border border-gray-200 rounded-lg shadow p-3 text-sm text-gray-500">
          검색 결과가 없습니다.
        </div>
      )}
    </div>
  )
}
