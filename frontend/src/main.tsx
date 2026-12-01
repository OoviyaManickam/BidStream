import React from 'react'
import ReactDOM from 'react-dom/client'
import './index.css'

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <div className="p-8 font-sans text-text">
      <h1 className="text-2xl font-semibold">BidStream</h1>
      <p className="text-muted font-mono">tokens loaded</p>
    </div>
  </React.StrictMode>,
)
