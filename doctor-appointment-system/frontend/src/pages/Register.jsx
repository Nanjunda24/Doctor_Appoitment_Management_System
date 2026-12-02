import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from '../AuthContext';
import Alert from '../components/Alert';
import AuthLayout from '../components/AuthLayout';

export default function Register() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '', confirmPassword: '' });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const [otpSent, setOtpSent] = useState(false);
  const [otpEmail, setOtpEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [resendIn, setResendIn] = useState(0);

  const set = (key) => (e) => setForm((current) => ({ ...current, [key]: e.target.value }));

  useEffect(() => {
    if (resendIn === 0) return undefined;
    const timer = window.setTimeout(() => setResendIn((remaining) => remaining - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [resendIn]);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    if (form.password !== form.confirmPassword) {
      setFieldErrors({ confirmPassword: 'Passwords do not match.' });
      return;
    }
    setBusy(true);
    try {
      const response = await api.register(form.name, form.email, form.password);
      setForm((current) => ({ ...current, email: response.email }));
      setOtpEmail(response.email);
      setResendIn(response.resendAfterSeconds);
      setOtpSent(true);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setBusy(false);
    }
  };

  const verify = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const data = await api.verifyRegistration(form.email, otp);
      login(data);
      navigate('/');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const resend = async () => {
    setError('');
    setFieldErrors({});
    setBusy(true);
    try {
      const response = await api.resendRegistrationOtp(form.email);
      setResendIn(response.resendAfterSeconds);
      setOtp('');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const changeDetails = () => {
    setOtpSent(false);
    setOtp('');
    setError('');
    setFieldErrors({});
  };

  const waitingToResend = form.email.trim().toLowerCase() === otpEmail && resendIn > 0;

  return (
    <AuthLayout
      title="Create your account"
      intro="Enter your details, then verify your email to finish signing up."
      asideHeading="One account for every appointment."
      asideText="Book with any doctor, see your visits in one list, and cancel when plans change."
    >
      <Alert>{error}</Alert>
      <form onSubmit={submit} className="form register-form">
        <label className="field">
          <span className="field-label">Full name</span>
          <input required autoComplete="name" value={form.name} onChange={set('name')} disabled={otpSent || busy} />
          {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
        </label>
        <label className="field">
          <span className="field-label">Email</span>
          <input type="email" required autoComplete="email" value={form.email} onChange={set('email')} disabled={otpSent || busy} />
          {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
        </label>
        <div className="register-password-row">
          <label className="field">
            <span className="field-label">Password</span>
            <input type="password" required minLength={8} autoComplete="new-password"
                   value={form.password} onChange={set('password')} disabled={otpSent || busy} />
            <span className="field-hint">At least 8 characters.</span>
            {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
          </label>
          <label className="field">
            <span className="field-label">Confirm password</span>
            <input type="password" required minLength={8} autoComplete="new-password"
                   value={form.confirmPassword} onChange={set('confirmPassword')} disabled={otpSent || busy} />
            {fieldErrors.confirmPassword && <span className="field-error">{fieldErrors.confirmPassword}</span>}
          </label>
        </div>
        {!otpSent && (
          <button className="btn btn-lg" disabled={busy || waitingToResend}>
            {busy ? 'Sending OTP...' : 'Send OTP'}
          </button>
        )}
        {!otpSent && waitingToResend && (
          <span className="field-hint">You can request another OTP in {resendIn}s.</span>
        )}
      </form>
      {otpSent && (
        <div className="otp-stage">
          <div className="otp-address" role="status">
            <span className="otp-mail-icon" aria-hidden="true">@</span>
            <span>OTP sent to <strong>{form.email}</strong></span>
          </div>
          <form onSubmit={verify} className="form">
            <label className="field">
              <span className="field-label">6-digit email OTP</span>
              <input
                className="otp-input"
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                pattern="[0-9]{6}"
                maxLength={6}
                required
                aria-label="6-digit email OTP"
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
              />
              <span className="field-hint">The OTP expires in 10 minutes.</span>
            </label>
            <button className="btn btn-lg" disabled={busy || otp.length !== 6}>
              {busy ? 'Verifying...' : 'Verify email and create account'}
            </button>
          </form>
          <div className="otp-actions">
            <button className="otp-link" type="button" disabled={busy || resendIn > 0} onClick={resend}>
              {resendIn > 0 ? `Resend OTP in ${resendIn}s` : 'Resend OTP'}
            </button>
            <button className="otp-link" type="button" disabled={busy} onClick={changeDetails}>
              Change details
            </button>
          </div>
        </div>
      )}
      <p className="auth-switch">Already have an account? <Link to="/login">Log in</Link></p>
    </AuthLayout>
  );
}
