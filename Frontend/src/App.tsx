import { Navigate, Route, Routes } from 'react-router'
import Layout from './Layout.tsx'
import ProfilePage from './pages/ProfilePage.tsx'
import ResultsPage from './pages/ResultsPage.tsx'
import SettingsPage from './pages/SettingsPage.tsx'
import WatchlistPage from './pages/WatchlistPage.tsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Navigate to="/results" replace />} />
        <Route path="results" element={<ResultsPage />} />
        <Route path="watchlist" element={<WatchlistPage />} />
        <Route path="profile" element={<ProfilePage />} />
        <Route path="settings" element={<SettingsPage />} />
      </Route>
    </Routes>
  )
}
