import type { DataSource } from '../types'

export interface Resolved<T> {
  data: T
  source: DataSource
}

export async function withFallback<T>(
  live: () => Promise<T>,
  mock: () => T,
): Promise<Resolved<T>> {
  try {
    const data = await live()
    return { data, source: 'LIVE' }
  } catch {
    return { data: mock(), source: 'SIMULATED' }
  }
}
