import type { ButtonHTMLAttributes } from 'react'

interface Props extends ButtonHTMLAttributes<HTMLButtonElement> { variant?: 'primary' | 'ghost' }

export function Button({ variant = 'primary', className = '', ...rest }: Props) {
  const base = 'rounded-[10px] px-4 py-2.5 text-[13px] font-semibold transition disabled:opacity-50'
  const styles =
    variant === 'primary'
      ? 'bg-accent-grad text-white shadow-elevated hover:brightness-110'
      : 'border border-border text-text hover:bg-border/40'
  return <button className={`${base} ${styles} ${className}`} {...rest} />
}
