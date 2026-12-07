import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MainPage } from './pages/MainPage'
import { RegionPage } from './pages/RegionPage'
import { BuildingPage } from './pages/BuildingPage'

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 10 * 60 * 1000, retry: 1 } },
})

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<MainPage />} />
          <Route path="/regions/:lawdCd" element={<RegionPage />} />
          <Route path="/buildings/:id" element={<BuildingPage />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  )
}
