import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import ProtectedRoute from './components/ProtectedRoute'
import CardsPage from './pages/CardsPage'
import CardDetailsPage from './pages/CardDetailsPage'
import Dashboard from './pages/Dashboard'
import CreditsPage from './pages/CreditsPage'
import CreditDetailsPage from './pages/CreditDetailsPage'
import Login from './pages/Login'
import Landing from './pages/Landing'
import Register from './pages/Register'
import TransferPage from './pages/TransferPage'
import ProfilePage from './pages/ProfilePage'
import SecurityPage from './pages/SecurityPage'
import NotificationsPage from './pages/NotificationsPage'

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
        <Route path="cards/:id" element={<CardDetailsPage />} />
        <Route path="credits" element={<CreditsPage />} />
        <Route path="credits/:id" element={<CreditDetailsPage />} />
        <Route path="accounts" element={<Navigate to="/app" replace />} />
        <Route path="transfer" element={<TransferPage />} />
        <Route path="profile" element={<ProfilePage />} />
        <Route path="security" element={<SecurityPage />} />
        <Route path="notifications" element={<NotificationsPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
