import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import 'bootstrap/dist/css/bootstrap.min.css'
import './index.css'
import './themes.css'
import { ThemeProvider } from './context/ThemeProvider'
import ThemeSwitcher from './components/ThemeSwitcher'
import App from './App.tsx'
import { AuthProvider } from './context/AuthContext.tsx'
import { PaymentTrackingProvider } from './context/PaymentTrackingContext.tsx'
import { NotificationProvider } from './context/NotificationContext.tsx'
import NotificationToasts from './components/NotificationToasts.tsx'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <ThemeProvider>
      <AuthProvider>
        <PaymentTrackingProvider>
          <NotificationProvider>
            <App />
            <NotificationToasts />
            <ThemeSwitcher />
          </NotificationProvider>
        </PaymentTrackingProvider>
      </AuthProvider>
      </ThemeProvider>
    </BrowserRouter>
  </StrictMode>,
)
