import React from 'react'
import ReactDOM from 'react-dom/client'
import { createBrowserRouter, RouterProvider, Navigate } from 'react-router-dom'
import './index.css'
import { ThemeProvider } from './theme/ThemeProvider'
import { AppShell } from './components/AppShell'
import { useAuth } from './store/auth'
import Login from './pages/Login'
import LiveAuctions from './pages/LiveAuctions'
import AuctionRoom from './pages/AuctionRoom'
import Profile from './pages/Profile'

function RequireAuth({ children }: { children: React.ReactNode }) {
  const token = useAuth((s) => s.token)
  return token ? <>{children}</> : <Navigate to="/login" replace />
}

const router = createBrowserRouter([
  { path: '/login', element: <Login /> },
  {
    path: '/',
    element: <AppShell />,
    children: [
      { index: true, element: <Navigate to="/live" replace /> },
      { path: 'live', element: <RequireAuth><LiveAuctions /></RequireAuth> },
      { path: 'live/:id', element: <RequireAuth><AuctionRoom /></RequireAuth> },
      { path: 'profile', element: <RequireAuth><Profile /></RequireAuth> },
    ],
  },
])

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <ThemeProvider>
      <RouterProvider router={router} />
    </ThemeProvider>
  </React.StrictMode>,
)
