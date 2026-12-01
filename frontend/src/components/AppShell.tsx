import { Outlet, useLocation } from 'react-router-dom'
import { motion } from 'framer-motion'
import { SidebarNav } from './SidebarNav'

export function AppShell() {
  const location = useLocation()
  return (
    <div className="grid h-full grid-cols-[216px_1fr] bg-bg">
      <SidebarNav />
      <motion.main
        key={location.pathname}
        className="overflow-auto p-6 md:p-8"
        initial={{ opacity: 0, y: 8 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.18 }}
      >
        <Outlet />
      </motion.main>
    </div>
  )
}
