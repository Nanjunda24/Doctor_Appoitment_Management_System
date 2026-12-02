import { useCallback, useEffect, useState } from 'react';
import { api, formatTime } from '../api';
import Alert from '../components/Alert';
import EmptyState from '../components/EmptyState';
import Pagination from '../components/Pagination';
import { dayNumber, monthShort, weekdayShort } from '../ui';

const EMPTY_DOCTOR = { name: '', email: '', password: '', specialty: '', experienceYears: 5, bio: '' };

const TABS = [
  ['overview', 'Overview'],
  ['doctors', 'Add a doctor'],
  ['appts', 'Appointments'],
  ['users', 'Users'],
];

export default function AdminDashboard() {
  const [tab, setTab] = useState('overview');
  const [stats, setStats] = useState(null);
  const [appts, setAppts] = useState(null);
  const [users, setUsers] = useState(null);
  const [apptPage, setApptPage] = useState(0);
  const [userPage, setUserPage] = useState(0);
  const [doctor, setDoctor] = useState(EMPTY_DOCTOR);
  const [fieldErrors, setFieldErrors] = useState({});
  const [confirming, setConfirming] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadStats = useCallback(() => {
    api.stats().then(setStats).catch((e) => setError(e.message));
  }, []);
  const loadAppts = useCallback(() => {
    api.adminAppointments({ page: apptPage, size: 10 }).then(setAppts).catch((e) => setError(e.message));
  }, [apptPage]);
  const loadUsers = useCallback(() => {
    api.users({ page: userPage, size: 10 }).then(setUsers).catch((e) => setError(e.message));
  }, [userPage]);

  useEffect(() => { loadStats(); }, [loadStats]);
  useEffect(() => { loadAppts(); }, [loadAppts]);
  useEffect(() => { loadUsers(); }, [loadUsers]);

  const addDoctor = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setFieldErrors({});
    try {
      const created = await api.createDoctor({ ...doctor, experienceYears: Number(doctor.experienceYears) });
      setSuccess(`Added ${created.name}. They can log in with the password you set.`);
      setDoctor(EMPTY_DOCTOR);
      loadStats();
      loadUsers();
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
    }
  };

  const cancel = async (id) => {
    setError('');
    try {
      await api.adminCancel(id);
    } catch (err) {
      setError(err.message);
    }
    setConfirming(null);
    loadAppts();
    loadStats();
  };

  const set = (key) => (e) => setDoctor({ ...doctor, [key]: e.target.value });

  const figures = stats && [
    ['Patients', stats.patients],
    ['Doctors', stats.doctors],
    ['Open slots', stats.availableSlots],
    ['Booked', stats.bookedAppointments],
    ['Cancelled', stats.cancelledAppointments],
  ];

  return (
    <>
      <h1 className="page-title">Admin</h1>
      <div className="seg" role="tablist">
        {TABS.map(([k, label]) => (
          <button key={k} role="tab" aria-selected={tab === k} onClick={() => setTab(k)}>{label}</button>
        ))}
      </div>
      <Alert>{error}</Alert>
      <Alert type="success">{success}</Alert>

      {tab === 'overview' && figures && (
        <div className="figures">
          {figures.map(([label, value]) => (
            <div key={label} className="figure">
              <strong>{value}</strong>
              <span>{label}</span>
            </div>
          ))}
        </div>
      )}

      {tab === 'doctors' && (
        <form className="panel admin-form" onSubmit={addDoctor}>
          <h2>Add a doctor</h2>
          <div className="admin-grid">
            <label className="field">
              <span className="field-label">Name</span>
              <input required value={doctor.name} onChange={set('name')} />
              {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
            </label>
            <label className="field">
              <span className="field-label">Specialty</span>
              <input required value={doctor.specialty} onChange={set('specialty')} />
              {fieldErrors.specialty && <span className="field-error">{fieldErrors.specialty}</span>}
            </label>
            <label className="field">
              <span className="field-label">Email</span>
              <input type="email" required value={doctor.email} onChange={set('email')} />
              {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
            </label>
            <label className="field">
              <span className="field-label">Temporary password</span>
              <input type="password" required minLength={8} value={doctor.password} onChange={set('password')} />
              {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
            </label>
            <label className="field">
              <span className="field-label">Years of practice</span>
              <input type="number" min={0} max={70} value={doctor.experienceYears} onChange={set('experienceYears')} />
            </label>
            <label className="field admin-wide">
              <span className="field-label">Short bio</span>
              <textarea rows={3} maxLength={1000} value={doctor.bio} onChange={set('bio')} />
            </label>
          </div>
          <button className="btn btn-lg">Add doctor</button>
        </form>
      )}

      {tab === 'appts' && (
        <>
          {appts && appts.content.length === 0 ? (
            <EmptyState title="No appointments yet">Bookings from every patient will appear here.</EmptyState>
          ) : (
            <div className="panel table-wrap">
              <table className="table">
                <thead><tr><th>When</th><th>Doctor</th><th>Patient</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {appts?.content.map((a) => (
                    <tr key={a.id}>
                      <td>{weekdayShort(a.startTime)} {dayNumber(a.startTime)} {monthShort(a.startTime)}, {formatTime(a.startTime)}</td>
                      <td>{a.doctorName}</td>
                      <td>{a.patientName}</td>
                      <td>
                        <span className={`status ${a.status === 'BOOKED' ? 'status-booked' : 'status-cancelled'}`}>
                          {a.status === 'BOOKED' ? 'Booked' : 'Cancelled'}
                        </span>
                      </td>
                      <td className="cell-right">
                        {a.status === 'BOOKED' && (
                          confirming === a.id ? (
                            <span className="inline-confirm">
                              <button className="btn btn-danger" onClick={() => cancel(a.id)}>Yes, cancel</button>
                              <button className="btn btn-quiet" onClick={() => setConfirming(null)}>Keep it</button>
                            </span>
                          ) : (
                            <button className="btn btn-quiet" onClick={() => setConfirming(a.id)}>Cancel</button>
                          )
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <Pagination data={appts} onChange={setApptPage} />
        </>
      )}

      {tab === 'users' && (
        <>
          <div className="panel table-wrap">
            <table className="table">
              <thead><tr><th>Name</th><th>Email</th><th>Role</th></tr></thead>
              <tbody>
                {users?.content.map((u) => (
                  <tr key={u.id}>
                    <td>{u.name}</td>
                    <td>{u.email}</td>
                    <td><span className="status status-role">{u.role.toLowerCase()}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination data={users} onChange={setUserPage} />
        </>
      )}
    </>
  );
}
