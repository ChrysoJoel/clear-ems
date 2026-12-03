import React, { useEffect, useState } from 'react';
import { Notice } from '../components/Common.jsx';
export default function Dashboard({ api }) {
    const [data, setData] = useState(null);
    const [error, setError] = useState('');
    useEffect(() => { api.get('/dashboard').then(setData).catch(e => setError(e.message)); }, [api]);
    return <><div className="page-head"><div><p className="eyebrow">OVERVIEW</p><h1>Dashboard</h1><p className="muted">A snapshot of your organization.</p></div></div><Notice error={error}/>{data ? <><div className="metrics">{[['Total employees', data.totalEmployees], ['Active employees', data.activeEmployees], ['Departments', data.departments], ['Pending leaves', data.pendingLeaves]].map(([label, value]) => <article className="metric" key={label}><span>{label}</span><strong>{value}</strong></article>)}</div><section className="panel"><h2>Department distribution</h2><p className="muted">Employee headcount, including inactive records</p>{data.departmentStats.map(d => <div className="bar-row" key={d.id}><span>{d.name}</span><div className="track"><div style={{ width: `${data.totalEmployees ? d.employeeCount / data.totalEmployees * 100 : 0}%` }}/></div><strong>{d.employeeCount}</strong></div>)}</section></> : !error && <p>Loading dashboard…</p>}</>;
}
