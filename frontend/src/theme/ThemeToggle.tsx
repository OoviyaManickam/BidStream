import { useTheme } from './ThemeProvider'

export function ThemeToggle() {
  const { theme, toggle } = useTheme()
  return (
    <button
      onClick={toggle}
      className="flex items-center justify-between w-full rounded-lg border border-border bg-surface px-3 py-2 text-xs text-muted"
      aria-label="Toggle theme"
    >
      <span>{theme === 'dark' ? '◐ Dark mode' : '☀ Light mode'}</span>
      <span className="inline-block h-[18px] w-[34px] rounded-full bg-border relative">
        <span
          className="absolute top-[2px] h-[14px] w-[14px] rounded-full bg-accent transition-all"
          style={{ left: theme === 'dark' ? 18 : 2 }}
        />
      </span>
    </button>
  )
}
