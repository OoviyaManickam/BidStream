import { NavLink, useNavigate } from 'react-router-dom'
import { ThemeToggle } from '../theme/ThemeToggle'
import { DataSourceBadge } from './DataSourceBadge'
import { useAuth } from '../store/auth'
import { useEffect, useRef, useState } from 'react'
import {
  getUnreadCount,
  getNotifications,
  markNotificationRead,
  markAllNotificationsRead,
  type UserNotification,
} from '../lib/liveClient'

const ITEMS = [
  { to: '/live', icon: '◉', label: 'Live Auctions', end: false },
  { to: '/profile', icon: '☻', label: 'Profile' },
]

const TYPE_ICON: Record<string, string> = {
  OUTBID: '⚠',
  WON: '🏆',
  BID_ACCEPTED: '✓',
  AUCTION_CLOSED: '⊗',
}

function NotificationBell() {
  const { token } = useAuth()
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<UserNotification[]>([])
  const panelRef = useRef<HTMLDivElement>(null)

  const refresh = async () => {
    if (!token) return
    try {
      const { count: n } = await getUnreadCount()
      setCount(n)
    } catch { /* not critical */ }
  }

  useEffect(() => {
    refresh()
    const id = setInterval(refresh, 10_000)
    return () => clearInterval(id)
  }, [token])

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (panelRef.current && !panelRef.current.contains(e.target as Node)) setOpen(false)
    }
    if (open) document.addEventListener('mousedown', handler)
    return () => document.removeEventListener('mousedown', handler)
  }, [open])

  const openPanel = async () => {
    setOpen(v => !v)
    if (!open) {
      try {
        const list = await getNotifications()
        setItems(list)
      } catch { /* ignore */ }
    }
  }

  const handleRead = async (id: number) => {
    await markNotificationRead(id)
    setItems(prev => prev.map(n => n.id === id ? { ...n, read: true } : n))
    setCount(prev => Math.max(0, prev - 1))
  }

  const handleReadAll = async () => {
    await markAllNotificationsRead()
    setItems(prev => prev.map(n => ({ ...n, read: true })))
    setCount(0)
  }

  if (!token) return null

  return (
    <div className="relative" ref={panelRef}>
      <button
        onClick={openPanel}
        className="flex w-full items-center justify-between rounded-[9px] border border-border px-3 py-2 text-[12px] hover:bg-border/40"
        title="Notifications"
      >
        <span className="flex items-center gap-1.5">
          <span>🔔</span>
          <span>Notifications</span>
        </span>
        {count > 0 && (
          <span className="rounded-full bg-accent px-1.5 py-0.5 text-[10px] font-bold text-white leading-none">
            {count > 99 ? '99+' : count}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute bottom-full left-0 mb-2 w-72 rounded-[10px] border border-border bg-sidebar shadow-lg z-50">
          <div className="flex items-center justify-between px-3 py-2.5 border-b border-border">
            <span className="text-[12px] font-semibold">Notifications</span>
            {items.some(n => !n.read) && (
              <button onClick={handleReadAll} className="text-[11px] text-muted hover:text-text">
                Mark all read
              </button>
            )}
          </div>
          <div className="max-h-64 overflow-y-auto">
            {items.length === 0 ? (
              <p className="px-3 py-4 text-center text-[12px] text-muted">No notifications yet</p>
            ) : (
              items.map(n => (
                <div
                  key={n.id}
                  className={`flex items-start gap-2 px-3 py-2.5 border-b border-border/50 last:border-0 cursor-pointer hover:bg-border/20 ${!n.read ? 'bg-accent/5' : ''}`}
                  onClick={() => !n.read && handleRead(n.id)}
                >
                  <span className="mt-0.5 text-sm">{TYPE_ICON[n.type] ?? '◉'}</span>
                  <div className="flex-1 min-w-0">
                    <p className="text-[12px] leading-snug break-words">{n.message}</p>
                    <p className="text-[10px] text-muted mt-0.5">
                      {new Date(n.createdAt).toLocaleString()}
                    </p>
                  </div>
                  {!n.read && <span className="mt-1 h-2 w-2 flex-shrink-0 rounded-full bg-accent" />}
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  )
}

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
        <NotificationBell />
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
