import { create } from 'zustand'
import type { DataSource } from '../types'

interface DataSourceState {
  source: DataSource
  setSource: (s: DataSource) => void
}

export const useDataSource = create<DataSourceState>((set) => ({
  source: 'LIVE',
  setSource: (source) => set({ source }),
}))
