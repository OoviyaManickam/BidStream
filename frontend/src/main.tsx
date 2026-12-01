import React from 'react'
import ReactDOM from 'react-dom/client'
import { createBrowserRouter, RouterProvider } from 'react-router-dom'
import './index.css'
import { ThemeProvider } from './theme/ThemeProvider'
import { AppShell } from './components/AppShell'
import Overview from './pages/Overview'
import BidRequests from './pages/BidRequests'
import Auctions from './pages/Auctions'
import Campaigns from './pages/Campaigns'
import Impressions from './pages/Impressions'

const router = createBrowserRouter([
  {
    path: '/',
    element: <AppShell />,
    children: [
      { index: true, element: <Overview /> },
      { path: 'bid-requests', element: <BidRequests /> },
      { path: 'auctions', element: <Auctions /> },
      { path: 'campaigns', element: <Campaigns /> },
      { path: 'impressions', element: <Impressions /> },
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
