import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import Alert from '../components/Alert';
import AuthLayout from '../components/AuthLayout';

export default function ForgotPassword() {
  const [step, setStep] = useState('request');
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const [resendIn, setResendIn] = useState(0);

  useEffect(() => {
    if (resendIn === 0) return undefined;
    const timer = window.setTimeout(() => setResendIn((remaining) => remaining - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [resendIn]);

  const requestCode = async (event) => {
    event.preventDefault();
    setError('');
    setNotice('');
    setBusy(true);
    try {
      const response = await api.requestPasswordReset(email);
      setEmail(response.email);
      setResendIn(response.resendAfterSeconds);
      setNotice(`${response.message} Check your inbox and spam folder.`);
      setStep('reset');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const resendCode = async () => {
    setError('');
    setNotice('');
    setBusy(true);
    try {
      const response = await api.requestPasswordReset(email);
      setResendIn(response.resendAfterSeconds);
      setOtp('');
      setNotice(`${response.message} Check your inbox and spam folder.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const submitReset = async (event) => {
    event.preventDefault();
    setError('');
    setNotice('');
    if (password !== confirmPassword) {
      setError('The passwords do not match.');
      return;
    }
    setBusy(true);
    try {
      await api.resetPassword(email, otp, password);
      setStep('done');
      setNotice('Your password has been updated. You can now log in.');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const changeEmail = () => {
    setError('');
    setNotice('');
    setOtp('');
    setResendIn(0);
    setStep('request');
  };

  const title = step === 'done' ? 'Password updated' : 'Reset your password';
  const intro = step === 'done'
    ? 'Your account is ready to use again.'
    : 'We’ll email you a one-time code so you can choose a new password.';

  return (
    <AuthLayout
      title={title}
      intro={intro}
      asideHeading="Let’s get you back to your care."
      asideText="Verify your email, choose a new password, and sign in again."
      asideExtra={
        <div className="recovery-note">
          <span className="recovery-note-mark" aria-hidden="true">✓</span>
          <span>Your reset code expires after 10 minutes.</span>
        </div>
      }
    >
      <Alert>{error}</Alert>
      {notice && <p className="notice notice-success" role="status">{notice}</p>}

      {step === 'request' && (
        <form onSubmit={requestCode} className="form recovery-form">
          <label className="field">
            <span className="field-label">Email address</span>
            <input
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
            />
            <span className="field-hint">Use the email address linked to your account.</span>
          </label>
          <button className="btn btn-lg" disabled={busy}>
            {busy ? 'Sending code...' : 'Send reset code'}
          </button>
          <Link className="forgot-link recovery-back" to="/login">Back to login</Link>
        </form>
      )}

      {step === 'reset' && (
        <>
          <div className="reset-code-panel">
            <span className="otp-mail-icon" aria-hidden="true">@</span>
            <p>
              Enter the 6-digit code sent to <strong>{email}</strong>.
              If an account exists for this address, the email should arrive shortly.
            </p>
          </div>
          <form onSubmit={submitReset} className="form recovery-form">
            <label className="field">
              <span className="field-label">Email verification code</span>
              <input
                className="otp-input"
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                pattern="[0-9]{6}"
                maxLength={6}
                required
                value={otp}
                onChange={(event) => setOtp(event.target.value.replace(/\D/g, '').slice(0, 6))}
              />
            </label>
            <label className="field">
              <span className="field-label">New password</span>
              <input
                type="password"
                autoComplete="new-password"
                minLength={8}
                maxLength={100}
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
              />
              <span className="field-hint">Use at least 8 characters.</span>
            </label>
            <label className="field">
              <span className="field-label">Confirm new password</span>
              <input
                type="password"
                autoComplete="new-password"
                minLength={8}
                maxLength={100}
                required
                value={confirmPassword}
                onChange={(event) => setConfirmPassword(event.target.value)}
              />
            </label>
            <button className="btn btn-lg" disabled={busy || otp.length !== 6}>
              {busy ? 'Updating password...' : 'Update password'}
            </button>
          </form>
          <div className="otp-actions">
            <button className="otp-link" type="button" disabled={busy || resendIn > 0} onClick={resendCode}>
              {resendIn > 0 ? `Resend code in ${resendIn}s` : 'Resend code'}
            </button>
            <button className="otp-link" type="button" disabled={busy} onClick={changeEmail}>
              Change email
            </button>
          </div>
        </>
      )}

      {step === 'done' && (
        <Link className="btn btn-lg recovery-login" to="/login">Return to login</Link>
      )}
    </AuthLayout>
  );
}
