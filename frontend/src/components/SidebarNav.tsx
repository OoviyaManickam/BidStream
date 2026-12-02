import { NavLink, useNavigate } from 'react-router-dom'
import { ThemeToggle } from '../theme/ThemeToggle'
import { DataSourceBadge } from './DataSourceBadge'
import { useAuth } from '../store/auth'

const ITEMS = [
  { to: '/live', icon: '◉', label: 'Live Auctions', end: false },
  { to: '/profile', icon: '☻', label: 'Profile' },
]

export function SidebarNav() {
  const { username, clear } = useAuth()
  const navigate = useNavigate()

  return (
    <aside className="flex w-[216px] flex-col border-r border-border bg-sidebar p-[14px_14px_18px]">
      <div className="flex items-center gap-2.5 px-2.5 pb-4 pt-1.5 text-[15px] font-bold">
        <span className="inline-block h-[22px] w-[22px] rounded-[7px] bg-accent-grad" /> BidStream
      </div>
      <nav className="flex flex-col gap-[3px]">
        {ITEMS.map((it) => (
          <NavLink
            key={it.to}
            to={it.to}
            end={it.end}
            className={({ isActive }) =>
              `flex items-center gap-[11px] rounded-[9px] px-3 py-2.5 text-[13.5px] font-medium transition ${
                isActive ? 'bg-accent/15 text-text ring-1 ring-accent/30' : 'text-muted hover:bg-border/40 hover:text-text'
              }`
            }
          >
            <span aria-hidden="true" className="w-4 text-center">{it.icon}</span> {it.label}
          </NavLink>
        ))}
      </nav>
      <div className="mt-auto flex flex-col gap-2.5 pt-3.5">
        {username ? (
          <div className="flex items-center justify-between rounded-[9px] border border-border px-3 py-2 text-[12px]">
            <span className="truncate">◉ {username}</span>
            <button onClick={() => { clear(); navigate('/login') }} className="text-muted hover:text-text">Log out</button>
          </div>
        ) : (
          <NavLink to="/login" className="rounded-[9px] border border-border px-3 py-2 text-center text-[12px] text-muted hover:text-text">
            Sign in to bid
          </NavLink>
        )}
        <DataSourceBadge />
        <ThemeToggle />
      </div>
    </aside>
  )
}
