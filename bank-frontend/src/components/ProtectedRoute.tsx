import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import type { ReactNode } from 'react'

export default function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated, user } = useAuth()
  const location = useLocation()
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />
  }
  if (user?.status === 'PENDING_PROFILE' && location.pathname !== '/app/profile') {
    return <Navigate to="/app/profile" replace />
  }
  return children
}
