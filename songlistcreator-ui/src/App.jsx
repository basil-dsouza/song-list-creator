import { useState } from 'react'
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom'
import axios from 'axios'
import SongList from './components/SongList'
import SongEditor from './components/SongEditor'
import SongViewer from './components/SongViewer'
import SetListList from './components/SetListList'
import SetListEditor from './components/SetListEditor'
import SetListViewer from './components/SetListViewer'
import ArrangerCatalog from './components/ArrangerCatalog'
import ManagePage from './components/ManagePage'
import DebugTools from './components/DebugTools'

// Configure Axios base URL — only needed for local development
if (import.meta.env.DEV) {
  axios.defaults.baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';
}

function App() {
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <Router>
      <div className="min-h-screen text-white font-body w-full max-w-full overflow-x-hidden">
        {/* ── Navigation ── */}
        <nav className="glass-panel mb-4 sm:mb-8 !rounded-none sm:!rounded-xl">
          <div className="flex justify-between items-center">
            {/* Left: avatar + brand */}
            <div className="flex items-center gap-3 sm:gap-6 min-w-0">
              <div className="flex items-center gap-2 sm:gap-3 pl-1 sm:pl-2 pr-2 sm:pr-4 py-1.5 bg-white/5 hover:bg-white/10 border border-amber-900/20 rounded-full transition-colors cursor-default shrink-0" title="Current User">
                <div className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-gradient-to-tr from-amber-600 to-yellow-500 flex items-center justify-center shadow-lg">
                  <span className="font-bold text-xs sm:text-sm text-navy-900">D</span>
                </div>
                <div className="text-left hidden sm:block">
                  <p className="text-sm font-medium leading-none">Default User</p>
                  <p className="text-[10px] text-gray-400 leading-none mt-1">Free Tier</p>
                </div>
              </div>

              <Link to="/" className="font-heading text-lg sm:text-2xl font-bold bg-clip-text text-transparent bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500 truncate flex items-center gap-2">
                <span className="text-2xl sm:text-3xl" aria-hidden="true">𝄞</span>
                <span className="hidden xs:inline">SongList Creator</span>
                <span className="xs:hidden">SLC</span>
              </Link>
            </div>

            {/* Right: desktop nav links */}
            <div className="hidden md:flex items-center gap-4">
              <Link to="/" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Songs</Link>
              <Link to="/setlists" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Set Lists</Link>
              <Link to="/arrangers" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Arrangers</Link>
              {import.meta.env.DEV && (
                <Link to="/debug" className="hover:text-red-300 transition-colors font-mono text-xs border border-red-500/30 px-2 py-1 rounded bg-red-500/10 text-red-400">Debug</Link>
              )}
              <Link to="/new" className="btn-primary">New Song</Link>
            </div>

            {/* Right: mobile hamburger */}
            <button
              className="md:hidden flex flex-col gap-1.5 p-2 rounded-lg hover:bg-white/10 transition-colors"
              onClick={() => setMenuOpen(!menuOpen)}
              aria-label="Toggle menu"
            >
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? 'rotate-45 translate-y-2' : ''}`} />
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? 'opacity-0' : ''}`} />
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? '-rotate-45 -translate-y-2' : ''}`} />
            </button>
          </div>

          {/* Mobile dropdown menu */}
          {menuOpen && (
            <div className="md:hidden mt-4 pt-4 border-t border-amber-900/20 flex flex-col gap-3">
              <Link to="/" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Songs</Link>
              <Link to="/setlists" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Set Lists</Link>
              <Link to="/arrangers" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Arrangers</Link>
              {import.meta.env.DEV && (
                <Link to="/debug" onClick={() => setMenuOpen(false)} className="text-red-400 hover:text-red-300 transition-colors py-2 text-xs font-mono">Debug Tools</Link>
              )}
              <Link to="/new" onClick={() => setMenuOpen(false)} className="btn-primary text-center">New Song</Link>
            </div>
          )}
        </nav>

        {/* ── Routes ── */}
        <Routes>
          <Route path="/" element={<SongList />} />
          <Route path="/new" element={<SongEditor />} />
          <Route path="/edit/:id" element={<SongEditor />} />
          <Route path="/song/:id" element={<SongViewer />} />
          <Route path="/setlists" element={<SetListList />} />
          <Route path="/setlists/new" element={<SetListEditor />} />
          <Route path="/setlists/view" element={<SetListViewer />} />
          <Route path="/setlists/:id" element={<SetListViewer />} />
          <Route path="/setlists/:id/edit" element={<SetListEditor />} />
          <Route path="/arrangers" element={<ArrangerCatalog />} />
          <Route path="/manage" element={<ManagePage />} />
          {import.meta.env.DEV && (
            <Route path="/debug" element={<DebugTools />} />
          )}
        </Routes>
      </div>
    </Router>
  )
}

export default App
