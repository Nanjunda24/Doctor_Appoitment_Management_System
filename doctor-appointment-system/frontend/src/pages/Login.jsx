import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from '../AuthContext';
import Alert from '../components/Alert';
import AuthLayout from '../components/AuthLayout';

const HOME_BY_ROLE = { PATIENT: '/', DOCTOR: '/doctor', ADMIN: '/admin' };

const DEMOS = [
  { label: 'Patient', detail: 'Book and manage visits', email: 'patient@demo.com', password: 'Patient@123' },
  { label: 'Doctor', detail: 'Manage your schedule', email: 'asha.rao@clinic.com', password: 'Doctor@123' },
  { label: 'Admin', detail: 'Manage the clinic', email: 'admin@clinic.com', password: 'Admin@123' },
];

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const authenticate = async ({ email, password }) => {
    setError('');
    setBusy(true);
    try {
      const data = await api.login(email, password);
      login(data);
      navigate(location.state?.from || HOME_BY_ROLE[data.role] || '/', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const submit = (e) => {
    e.preventDefault();
    authenticate(form);
  };

  const demoButtons = import.meta.env.DEV ? (
    <div className="demo">
      <p>Log in directly with a demo account:</p>
      <div className="demo-row">
        {DEMOS.map((d) => (
          <button
            key={d.label}
            type="button"
            className="demo-btn"
            disabled={busy}
            onClick={() => authenticate(d)}
          >
            <strong>{d.label}</strong>
            <small>{d.detail}</small>
          </button>
        ))}
      </div>
    </div>
  ) : null;

  return (
    <AuthLayout
      title="Log in"
      intro="Pick up where you left off."
      asideHeading="Open times, booked in a couple of taps."
      asideText="Choose a doctor, choose a time, confirm. Cancelling later frees the time for someone else."
      asideExtra={demoButtons}
    >
      <Alert>{error}</Alert>
      <form onSubmit={submit} className="form">
        <label className="field">
          <span className="field-label">Email</span>
          <input type="email" required autoComplete="email" value={form.email}
                 onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </label>
        <div className="login-password">
          <label className="field">
            <span className="field-label">Password</span>
            <input type="password" required autoComplete="current-password" value={form.password}
                   onChange={(e) => setForm({ ...form, password: e.target.value })} />
          </label>
          <Link className="forgot-link" to="/forgot-password">Forgot password?</Link>
        </div>
        <button className="btn btn-lg" disabled={busy}>{busy ? 'Logging in...' : 'Log in'}</button>
      </form>
      <p className="auth-switch">New to CareSlot? <Link to="/register">Create an account</Link></p>
    </AuthLayout>
  );
}
