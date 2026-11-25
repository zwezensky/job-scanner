import { NavLink, Outlet } from 'react-router'

export default function Layout() {
  return (
    <>
      <header className="nav-bar">
        <span className="app-name">JobScanner</span>
        <nav>
          <NavLink to="/results">Results</NavLink>
          <NavLink to="/watchlist">Watchlist</NavLink>
          <NavLink to="/profile">Profile</NavLink>
          <NavLink to="/settings">Settings</NavLink>
        </nav>
      </header>
      <main>
        <Outlet />
      </main>
    </>
  )
}
