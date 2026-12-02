import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, formatTime } from '../api';
import { useAuth } from '../AuthContext';
import Alert from '../components/Alert';
import Avatar from '../components/Avatar';
import EmptyState from '../components/EmptyState';
import {
  dayKey, dayLong, dayNumber, minutesBetween, monthShort, prefersReducedMotion, weekdayShort,
} from '../ui';

const PAGE_SIZE = 48;

export default function DoctorDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const ticketRef = useRef(null);

  const [doctor, setDoctor] = useState(null);
  const [slots, setSlots] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, last: true });
  const [loading, setLoading] = useState(true);
  const [dayChoice, setDayChoice] = useState(null);
  const [selected, setSelected] = useState(null);
  const [reason, setReason] = useState('');
  const [booked, setBooked] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const loadFirst = useCallback(async () => {
    try {
      const res = await api.doctorSlots(id, { page: 0, size: PAGE_SIZE });
      setSlots(res.content);
      setPageInfo({ page: res.page, last: res.last });
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }, [id]);

  const loadMore = async () => {
    try {
      const res = await api.doctorSlots(id, { page: pageInfo.page + 1, size: PAGE_SIZE });
      setSlots((s) => [...s, ...res.content]);
      setPageInfo({ page: res.page, last: res.last });
    } catch (e) {
      setError(e.message);
    }
  };

  useEffect(() => {
    api.doctor(id).then(setDoctor).catch((e) => setError(e.message));
  }, [id]);

  useEffect(() => { loadFirst(); }, [loadFirst]);

  // bring the ticket into view when a time is picked
  useEffect(() => {
    if ((selected || booked) && ticketRef.current) {
      ticketRef.current.scrollIntoView({ behavior: prefersReducedMotion() ? 'auto' : 'smooth', block: 'nearest' });
    }
  }, [selected, booked]);

  const days = useMemo(() => {
    const map = new Map();
    slots.forEach((s) => {
      const k = dayKey(s.startTime);
      if (!map.has(k)) map.set(k, []);
      map.get(k).push(s);
    });
    return [...map.entries()].map(([key, list]) => ({ key, list }));
  }, [slots]);

  const activeDay = days.find((d) => d.key === dayChoice) || days[0];

  const pick = (slot) => {
    setError('');
    setBooked(null);
    if (!user) {
      navigate('/login', { state: { from: `/doctors/${id}` } });
      return;
    }
    if (user.role !== 'PATIENT') {
      setError('Only patient accounts can book. Log in with a patient account to continue.');
      return;
    }
    setSelected(slot);
  };

  const confirm = async () => {
    setBusy(true);
    setError('');
    try {
      const appointment = await api.book(selected.id, reason.trim());
      setBooked(appointment);
      setSelected(null);
      setReason('');
    } catch (err) {
      // for example a 409: someone else took this time a moment ago
      setError(err.message);
      setSelected(null);
    } finally {
      setBusy(false);
      loadFirst();
    }
  };

  return (
    <>
      <Link to="/" className="backlink">Back to all doctors</Link>

      <div className="detail">
        <aside className="profile">
          {doctor ? (
            <>
              <Avatar name={doctor.name} size={92} />
              <h1>{doctor.name}</h1>
              <p className="profile-spec">{doctor.specialty}</p>
              <p className="profile-years">{doctor.experienceYears} years of practice</p>
              {doctor.bio && <p className="profile-bio">{doctor.bio}</p>}
            </>
          ) : (
            <>
              <span className="skel skel-circle" style={{ width: 92, height: 92 }} />
              <span className="skel skel-line" style={{ width: '70%', height: 28 }} />
              <span className="skel skel-line" style={{ width: '40%' }} />
            </>
          )}
        </aside>

        <section className="schedule">
          <h2>Pick a time</h2>
          <Alert>{error}</Alert>

          {loading && <div className="skel skel-block" aria-busy="true" />}

          {!loading && days.length === 0 && (
            <EmptyState title="No open times right now">
              This doctor has no free slots. Check back soon, or try another doctor.
            </EmptyState>
          )}

          {days.length > 0 && (
            <>
              <div className="days" role="tablist" aria-label="Choose a day">
                {days.map((d) => (
                  <button
                    key={d.key}
                    role="tab"
                    aria-selected={activeDay?.key === d.key}
                    className="day"
                    onClick={() => setDayChoice(d.key)}
                  >
                    <span className="day-name">{weekdayShort(d.list[0].startTime)}</span>
                    <span className="day-num">{dayNumber(d.list[0].startTime)}</span>
                    <span className="day-count">{d.list.length} open</span>
                  </button>
                ))}
              </div>
              {!pageInfo.last && (
                <button className="btn btn-quiet more" onClick={loadMore}>Show later days</button>
              )}

              <h3 className="day-title">{dayLong(activeDay.list[0].startTime)}</h3>
              <div className="times">
                {activeDay.list.map((s) => (
                  <button
                    key={s.id}
                    className="time"
                    aria-pressed={selected?.id === s.id}
                    onClick={() => pick(s)}
                  >
                    {formatTime(s.startTime)}
                  </button>
                ))}
              </div>
            </>
          )}

          <div ref={ticketRef}>
            {selected && doctor && (
              <div className="ticket ticket-new">
                <div className="ticket-stub">
                  <span className="stub-small">{weekdayShort(selected.startTime)}</span>
                  <span className="stub-big">{formatTime(selected.startTime)}</span>
                  <span className="stub-small">{dayNumber(selected.startTime)} {monthShort(selected.startTime)}</span>
                </div>
                <div className="ticket-main">
                  <h3>{minutesBetween(selected.startTime, selected.endTime)} minute visit with {doctor.name}</h3>
                  <label className="field">
                    <span className="field-label">Reason for visit (optional)</span>
                    <textarea rows={2} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
                  </label>
                  <div className="ticket-actions">
                    <button className="btn btn-lg" onClick={confirm} disabled={busy}>
                      {busy ? 'Booking...' : 'Book this time'}
                    </button>
                    <button className="btn btn-quiet" onClick={() => setSelected(null)}>Choose another time</button>
                  </div>
                </div>
              </div>
            )}

            {booked && (
              <div className="ticket ticket-done">
                <div className="ticket-stub">
                  <svg className="check" viewBox="0 0 52 52" aria-hidden="true">
                    <circle cx="26" cy="26" r="23" />
                    <path d="M15 27l8 8 15-17" />
                  </svg>
                  <span className="stub-small">Booked</span>
                </div>
                <div className="ticket-main">
                  <h3>You're booked with {booked.doctorName}</h3>
                  <p className="ticket-line">
                    {dayLong(booked.startTime)} at {formatTime(booked.startTime)}.
                  </p>
                  <div className="ticket-actions">
                    <Link className="btn" to="/my-appointments">View my appointments</Link>
                    <button className="btn btn-quiet" onClick={() => setBooked(null)}>Book another time</button>
                  </div>
                </div>
              </div>
            )}
          </div>
        </section>
      </div>
    </>
  );
}
