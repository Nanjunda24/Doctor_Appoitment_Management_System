import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatTime } from '../api';
import Alert from '../components/Alert';
import EmptyState from '../components/EmptyState';
import Pagination from '../components/Pagination';
import { dayNumber, monthShort, weekdayShort } from '../ui';

function statusOf(a) {
  if (a.status === 'CANCELLED') return { key: 'cancelled', label: 'Cancelled' };
  if (new Date(a.startTime) < new Date()) return { key: 'past', label: 'Past' };
  return { key: 'booked', label: 'Upcoming' };
}

export default function MyAppointments() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [confirming, setConfirming] = useState(null);

  const load = useCallback(() => {
    api.myAppointments({ page, size: 8 }).then(setData).catch((e) => setError(e.message));
  }, [page]);

  useEffect(() => { load(); }, [load]);

  const cancel = async (id) => {
    setError('');
    try {
      await api.cancelMine(id);
    } catch (err) {
      setError(err.message);
    }
    setConfirming(null);
    load();
  };

  return (
    <>
      <h1 className="page-title">My appointments</h1>
      <Alert>{error}</Alert>

      {data && data.content.length === 0 && (
        <EmptyState
          title="No appointments yet"
          action={<Link className="btn" to="/">Find a doctor</Link>}
        >
          When you book a time, it shows up here.
        </EmptyState>
      )}

      <div className="stack">
        {data?.content.map((a) => {
          const st = statusOf(a);
          return (
            <article key={a.id} className={`ticket ticket-row ticket-${st.key}`}>
              <div className="ticket-stub">
                <span className="stub-small">{weekdayShort(a.startTime)}</span>
                <span className="stub-big">{dayNumber(a.startTime)}</span>
                <span className="stub-small">{monthShort(a.startTime)}</span>
              </div>
              <div className="ticket-main row-main">
                <div>
                  <h3>{a.doctorName}</h3>
                  <p className="ticket-line">
                    {formatTime(a.startTime)} to {formatTime(a.endTime)}, {a.specialty}
                  </p>
                  {a.reason && <p className="ticket-reason">Reason: {a.reason}</p>}
                </div>
                <div className="row-side">
                  <span className={`status status-${st.key}`}>{st.label}</span>
                  {st.key === 'booked' && (
                    confirming === a.id ? (
                      <span className="inline-confirm">
                        <button className="btn btn-danger" onClick={() => cancel(a.id)}>Yes, cancel</button>
                        <button className="btn btn-quiet" onClick={() => setConfirming(null)}>Keep it</button>
                      </span>
                    ) : (
                      <button className="btn btn-quiet" onClick={() => setConfirming(a.id)}>Cancel</button>
                    )
                  )}
                </div>
              </div>
            </article>
          );
        })}
      </div>
      <Pagination data={data} onChange={setPage} />
    </>
  );
}
