import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import ProtectedRoute from './components/ProtectedRoute'
import AccountsPage from './pages/AccountsPage'
import CardsPage from './pages/CardsPage'
import Dashboard from './pages/Dashboard'
import CreditsPage from './pages/CreditsPage'
import Login from './pages/Login'
import Landing from './pages/Landing'
import Register from './pages/Register'
import TransferPage from './pages/TransferPage'
import ProfilePage from './pages/ProfilePage'

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route
        path="/app"
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="cards" element={<CardsPage />} />
        <Route path="credits" element={<CreditsPage />} />
        <Route path="accounts" element={<AccountsPage />} />
        <Route path="transfer" element={<TransferPage />} />
        <Route path="profile" element={<ProfilePage />} />
      </Route>
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
