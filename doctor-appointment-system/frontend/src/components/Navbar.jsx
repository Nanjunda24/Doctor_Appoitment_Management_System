import { NavLink, Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../AuthContext';
import Avatar from './Avatar';

const linkClass = ({ isActive }) => (isActive ? 'toplink is-active' : 'toplink');

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <header className="topbar">
      <div className="wrap topbar-inner">
        <Link to="/" className="brand" aria-label="CareSlot home">
          <svg className="brand-mark" viewBox="0 0 32 32" aria-hidden="true">
            <rect width="32" height="32" rx="10" fill="currentColor" />
            <path d="M16 8v16M8 16h16" stroke="#fff" strokeWidth="3.2" strokeLinecap="round" />
          </svg>
          <span>CareSlot</span>
        </Link>

        <nav className="topnav" aria-label="Main">
          <NavLink to="/" end className={linkClass}>Find a doctor</NavLink>
          {user?.role === 'PATIENT' && <NavLink to="/my-appointments" className={linkClass}>My appointments</NavLink>}
          {user?.role === 'DOCTOR' && <NavLink to="/doctor" className={linkClass}>My schedule</NavLink>}
          {user?.role === 'ADMIN' && <NavLink to="/admin" className={linkClass}>Admin</NavLink>}
        </nav>

        <div className="topuser">
          {user ? (
            <>
              <Avatar name={user.name} size={34} />
              <span className="topuser-text">
                <strong>{user.name}</strong>
                <small>{user.role.toLowerCase()}</small>
              </span>
              <button className="btn btn-quiet" onClick={handleLogout}>Log out</button>
            </>
          ) : (
            <>
              <Link className="btn btn-quiet" to="/login">Log in</Link>
              <Link className="btn" to="/register">Sign up</Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
