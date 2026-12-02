import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatDateTime } from '../api';
import Alert from '../components/Alert';
import Avatar from '../components/Avatar';
import EmptyState from '../components/EmptyState';
import Pagination from '../components/Pagination';

export default function Doctors() {
  const [specialties, setSpecialties] = useState([]);
  const [specialty, setSpecialty] = useState('');
  const [nameInput, setNameInput] = useState('');
  const [name, setName] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [nextSlot, setNextSlot] = useState({}); // doctorId -> slot | null (undefined while loading)
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.specialties().then(setSpecialties).catch(() => {});
  }, []);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');
    api.searchDoctors({ specialty, name, page, size: 6 })
      .then((res) => {
        if (cancelled) return;
        setData(res);
        // look up each doctor's soonest open time so patients can compare at a glance
        res.content.forEach((d) => {
          api.doctorSlots(d.id, { size: 1 })
            .then((s) => { if (!cancelled) setNextSlot((prev) => ({ ...prev, [d.id]: s.content[0] || null })); })
            .catch(() => { if (!cancelled) setNextSlot((prev) => ({ ...prev, [d.id]: null })); });
        });
      })
      .catch((err) => { if (!cancelled) setError(err.message); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [specialty, name, page]);

  const onSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setName(nameInput.trim());
  };

  const pickSpecialty = (s) => {
    setPage(0);
    setSpecialty(s);
  };

  return (
    <>
      <section className="hero">
        <div className="hero-copy">
          <p className="eyebrow"><span className="eyebrow-dot" /> Care that fits your schedule</p>
          <h1>Feel better with the right doctor.</h1>
          <p className="lede">Find trusted care, explore real appointment times, and book a visit that works for you.</p>

          <form className="finder" onSubmit={onSearch} role="search">
            <svg className="finder-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="7" fill="none" stroke="currentColor" strokeWidth="2" />
              <path d="M16.5 16.5L21 21" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
            </svg>
            <input
              aria-label="Doctor name"
              placeholder="Search doctors by name"
              value={nameInput}
              onChange={(e) => setNameInput(e.target.value)}
            />
            <button className="btn">Find a doctor</button>
          </form>

          <div className="chips" role="group" aria-label="Filter by specialty">
            <button className="chip" aria-pressed={specialty === ''} onClick={() => pickSpecialty('')}>All specialties</button>
            {specialties.map((s) => (
              <button key={s} className="chip" aria-pressed={specialty === s} onClick={() => pickSpecialty(s)}>
                {s}
              </button>
            ))}
          </div>
        </div>

        <aside className="hero-art" aria-hidden="true">
          <div className="hero-art-orbit" />
          <div className="hero-art-card">
            <div className="hero-art-top">
              <span className="hero-art-icon">+</span>
              <span>Care, made simple</span>
              <span className="hero-art-dots">...</span>
            </div>
            <div className="hero-art-calendar">
              <div className="hero-art-calendar-head">
                <span>Choose a time</span>
                <span className="hero-art-calendar-icon">[]</span>
              </div>
              <div className="hero-art-days">
                <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span>
              </div>
              <div className="hero-art-times">
                <span>9:30</span><span className="is-picked">10:15</span><span>11:00</span>
              </div>
            </div>
            <div className="hero-art-footer">
              <span className="hero-art-check" />
              <span>Appointments on your schedule</span>
            </div>
          </div>
          <span className="hero-art-spark hero-art-spark-one">*</span>
          <span className="hero-art-spark hero-art-spark-two">+</span>
        </aside>
      </section>

      <Alert>{error}</Alert>

      {!data && loading && (
        <div className="doc-grid" aria-busy="true">
          {[0, 1, 2, 3, 4, 5].map((i) => (
            <div key={i} className="doc skel-card">
              <span className="skel skel-circle" />
              <div className="skel-stack">
                <span className="skel skel-line" style={{ width: '60%' }} />
                <span className="skel skel-line" style={{ width: '40%' }} />
                <span className="skel skel-line" style={{ width: '80%' }} />
              </div>
            </div>
          ))}
        </div>
      )}

      {data && (
        <section className={loading ? 'is-refreshing' : undefined}>
          <p className="count">
            {data.totalElements} doctor{data.totalElements === 1 ? '' : 's'}
            {specialty && ` in ${specialty}`}
            {name && ` matching "${name}"`}
          </p>

          {data.content.length === 0 ? (
            <EmptyState
              title="No doctors match that search"
              action={
                <button className="btn btn-outline" onClick={() => { setNameInput(''); setName(''); pickSpecialty(''); }}>
                  Clear filters
                </button>
              }
            >
              Try a different name or pick another specialty.
            </EmptyState>
          ) : (
            <div className="doc-grid">
              {data.content.map((d) => {
                const slot = nextSlot[d.id];
                return (
                  <Link key={d.id} to={`/doctors/${d.id}`} className="doc">
                    <Avatar name={d.name} size={60} />
                    <div className="doc-body">
                      <h3>{d.name}</h3>
                      <p className="doc-meta">{d.specialty}, {d.experienceYears} years of practice</p>
                      {d.bio && <p className="doc-bio">{d.bio}</p>}
                      {slot === undefined ? (
                        <span className="skel skel-line" style={{ width: 150 }} />
                      ) : slot ? (
                        <span className="nextopen"><span className="dot" />Next open {formatDateTime(slot.startTime)}</span>
                      ) : (
                        <span className="nextopen nextopen-none">No open times right now</span>
                      )}
                    </div>
                  </Link>
                );
              })}
            </div>
          )}
          <Pagination data={data} onChange={setPage} />
        </section>
      )}
    </>
  );
}
