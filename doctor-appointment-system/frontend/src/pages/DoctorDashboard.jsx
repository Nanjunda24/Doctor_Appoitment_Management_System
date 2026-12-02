import { useCallback, useEffect, useMemo, useState } from 'react';
import { api, formatTime } from '../api';
import Alert from '../components/Alert';
import EmptyState from '../components/EmptyState';
import Pagination from '../components/Pagination';
import { dayNumber, monthShort, weekdayShort } from '../ui';

const MAX_SLOTS = 48;

function tomorrow() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export default function DoctorDashboard() {
  const [tab, setTab] = useState('slots');
  const [slots, setSlots] = useState(null);
  const [appts, setAppts] = useState(null);
  const [slotPage, setSlotPage] = useState(0);
  const [apptPage, setApptPage] = useState(0);
  const [form, setForm] = useState({ date: tomorrow(), fromTime: '09:00', toTime: '12:00', slotMinutes: 30 });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadSlots = useCallback(() => {
    api.mySlots({ page: slotPage, size: 10 }).then(setSlots).catch((e) => setError(e.message));
  }, [slotPage]);

  const loadAppts = useCallback(() => {
    api.doctorAppointments({ page: apptPage, size: 10 }).then(setAppts).catch((e) => setError(e.message));
  }, [apptPage]);

  useEffect(() => { loadSlots(); }, [loadSlots]);
  useEffect(() => { loadAppts(); }, [loadAppts]);

  // how many slots the form will create, shown before publishing
  const count = useMemo(() => {
    const [fh, fm] = form.fromTime.split(':').map(Number);
    const [th, tm] = form.toTime.split(':').map(Number);
    const minutes = th * 60 + tm - (fh * 60 + fm);
    return Math.max(0, Math.floor(minutes / Number(form.slotMinutes)));
  }, [form]);

  const publish = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const created = await api.createBulkSlots({ ...form, slotMinutes: Number(form.slotMinutes) });
      setSuccess(`Published ${created.length} slots. Patients can book them now.`);
      setSlotPage(0);
      loadSlots();
    } catch (err) {
      setError(err.message);
    }
  };

  const remove = async (id) => {
    setError('');
    setSuccess('');
    try {
      await api.deleteSlot(id);
    } catch (err) {
      setError(err.message);
    }
    loadSlots();
  };

  let hint = '';
  if (count === 0) hint = 'Choose an end time that is later than the start time.';
  else if (count > MAX_SLOTS) hint = `That makes ${count} slots. Publish at most ${MAX_SLOTS} at once.`;
  else hint = `This will publish ${count} slot${count === 1 ? '' : 's'} of ${form.slotMinutes} minutes.`;

  return (
    <>
      <h1 className="page-title">My schedule</h1>
      <div className="seg" role="tablist">
        <button role="tab" aria-selected={tab === 'slots'} onClick={() => setTab('slots')}>Slots</button>
        <button role="tab" aria-selected={tab === 'appts'} onClick={() => setTab('appts')}>Appointments</button>
      </div>
      <Alert>{error}</Alert>
      <Alert type="success">{success}</Alert>

      {tab === 'slots' && (
        <>
          <form className="panel publisher" onSubmit={publish}>
            <h2>Publish open times</h2>
            <div className="publisher-grid">
              <label className="field">
                <span className="field-label">Date</span>
                <input type="date" required min={tomorrow()} value={form.date}
                       onChange={(e) => setForm({ ...form, date: e.target.value })} />
              </label>
              <label className="field">
                <span className="field-label">From</span>
                <input type="time" required value={form.fromTime}
                       onChange={(e) => setForm({ ...form, fromTime: e.target.value })} />
              </label>
              <label className="field">
                <span className="field-label">To</span>
                <input type="time" required value={form.toTime}
                       onChange={(e) => setForm({ ...form, toTime: e.target.value })} />
              </label>
              <label className="field">
                <span className="field-label">Minutes per visit</span>
                <select value={form.slotMinutes} onChange={(e) => setForm({ ...form, slotMinutes: e.target.value })}>
                  {[15, 20, 30, 45, 60].map((m) => <option key={m} value={m}>{m}</option>)}
                </select>
              </label>
            </div>
            <div className="publisher-foot">
              <p className="field-hint">{hint}</p>
              <button className="btn" disabled={count === 0 || count > MAX_SLOTS}>Publish slots</button>
            </div>
          </form>

          {slots && slots.content.length === 0 ? (
            <EmptyState title="No slots yet">Publish your first open times above so patients can book you.</EmptyState>
          ) : (
            <div className="panel table-wrap">
              <table className="table">
                <thead><tr><th>Day</th><th>Time</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {slots?.content.map((s) => (
                    <tr key={s.id}>
                      <td>{weekdayShort(s.startTime)} {dayNumber(s.startTime)} {monthShort(s.startTime)}</td>
                      <td>{formatTime(s.startTime)} to {formatTime(s.endTime)}</td>
                      <td>
                        <span className={`status ${s.status === 'AVAILABLE' ? 'status-open' : 'status-booked'}`}>
                          {s.status === 'AVAILABLE' ? 'Open' : 'Booked'}
                        </span>
                      </td>
                      <td className="cell-right">
                        {s.status === 'AVAILABLE' && (
                          <button className="btn btn-quiet" onClick={() => remove(s.id)}>Remove</button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <Pagination data={slots} onChange={setSlotPage} />
        </>
      )}

      {tab === 'appts' && (
        <>
          {appts && appts.content.length === 0 ? (
            <EmptyState title="No appointments yet">Booked visits appear here as patients pick your open times.</EmptyState>
          ) : (
            <div className="panel table-wrap">
              <table className="table">
                <thead><tr><th>When</th><th>Patient</th><th>Reason</th><th>Status</th></tr></thead>
                <tbody>
                  {appts?.content.map((a) => (
                    <tr key={a.id}>
                      <td>{weekdayShort(a.startTime)} {dayNumber(a.startTime)} {monthShort(a.startTime)}, {formatTime(a.startTime)}</td>
                      <td>{a.patientName}<br /><span className="muted">{a.patientEmail}</span></td>
                      <td>{a.reason || 'Not given'}</td>
                      <td>
                        <span className={`status ${a.status === 'BOOKED' ? 'status-booked' : 'status-cancelled'}`}>
                          {a.status === 'BOOKED' ? 'Booked' : 'Cancelled'}
                        </span>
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
    </>
  );
}
