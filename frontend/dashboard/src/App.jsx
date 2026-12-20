import React, { useCallback, useEffect, useState } from 'react';

const ANALYTICS = import.meta.env.VITE_ANALYTICS_URL || 'http://localhost:8082';
const GEO = import.meta.env.VITE_GEO_URL || 'http://localhost:8083';

async function get(base, path, key) {
  const res = await fetch(base + path, { headers: key ? { 'X-API-Key': key } : {} });
  if (!res.ok) throw new Error(`${path}: ${res.status} ${res.statusText}`);
  return res.json();
}

export default function App() {
  const [key, setKey] = useState('');
  const [summary, setSummary] = useState(null);
  const [risk, setRisk] = useState([]);
  const [cells, setCells] = useState([]);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    try {
      setError('');
      const [s, r, c] = await Promise.all([
        get(ANALYTICS, '/analytics/summary', key),
        get(ANALYTICS, '/analytics/risk', key),
        get(GEO, '/geo/activity', key),
      ]);
      setSummary(s); setRisk(r); setCells(c);
    } catch (e) { setError(e.message); }
  }, [key]);

  useEffect(() => { load(); }, [load]);

  return (
    <main>
      <h1>CDR Dashboard</h1>
      <div className="bar">
        <input type="password" placeholder="API key (if the services require one)" value={key} onChange={e => setKey(e.target.value)} />
        <button onClick={load}>Refresh</button>
      </div>
      {error && <p className="err">{error}</p>}
      {summary && (
        <section className="cards">
          <div><b>{summary.records}</b><span>records</span></div>
          <div><b>{summary.uniqueCallers}</b><span>callers</span></div>
          <div><b>{summary.uniqueDevices}</b><span>devices</span></div>
          <div><b>{summary.avgSeconds}s</b><span>avg call</span></div>
        </section>
      )}
      <h2>Caller risk</h2>
      {risk.length === 0 ? <p className="muted">No data yet. POST records to the ingestion service.</p> : (
        <table><thead><tr><th>Number</th><th>Calls</th><th>Score</th><th>Level</th><th>Why</th></tr></thead>
          <tbody>{risk.map(r => (
            <tr key={r.number}><td>{r.number}</td><td>{r.calls}</td><td>{r.score}</td>
              <td className={'lvl ' + r.level}>{r.level}</td><td>{r.reasons.join('; ') || '-'}</td></tr>))}
          </tbody></table>
      )}
      <h2>Activity by cell</h2>
      {cells.length === 0 ? <p className="muted">No cell data.</p> : (
        <table><thead><tr><th>Cell</th><th>Calls</th><th>Location</th></tr></thead>
          <tbody>{cells.map(c => (
            <tr key={c.cellId}><td>{c.cellId}</td><td>{c.calls}</td>
              <td>{c.located ? `${c.lat}, ${c.lon}` : 'not in cells.csv'}</td></tr>))}
          </tbody></table>
      )}
    </main>
  );
}
