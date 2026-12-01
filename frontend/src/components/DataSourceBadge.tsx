import { useDataSource } from '../store/dataSource'

export function DataSourceBadge() {
  const source = useDataSource((s) => s.source)
  const live = source === 'LIVE'
  return (
    <div
      className={`flex items-center gap-2 rounded-lg px-3 py-2 text-[11px] font-semibold ${
        live ? 'bg-success/12 text-success' : 'bg-warning/12 text-warning'
      }`}
    >
      <span className={`h-[7px] w-[7px] rounded-full ${live ? 'bg-success' : 'bg-warning'}`} />
      {live ? 'LIVE · gateway :8080' : 'SIMULATED · mock data'}
    </div>
  )
}
