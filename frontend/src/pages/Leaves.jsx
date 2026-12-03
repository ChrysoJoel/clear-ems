import React, { useEffect, useState } from 'react';
import { Empty, Field, Notice, Status } from '../components/Common.jsx';
const blank = { employeeId: '', startDate: '', endDate: '', reason: '' };
export default function Leaves({ api, role }) {
    const [items, setItems] = useState(null);
    const [employees, setEmployees] = useState([]);
    const [form, setForm] = useState(blank);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [busy, setBusy] = useState(false);
    async function load() { try {
        setItems(await api.get('/leaves'));
    }
    catch (e) {
        setError(e.message);
    } }
    useEffect(() => { load(); if (role !== 'DEMO') {
        (async () => { try {
            let all = [];
            let page = 0;
            let result;
            do {
                result = await api.get(`/employees?active=true&size=100&page=${page++}`);
                all.push(...result.content);
            } while (page < result.totalPages);
            setEmployees(all);
        }
        catch (e) {
            setError(e.message);
        } })();
    } }, [api, role]);
    function set(key, value) { setForm(old => ({ ...old, [key]: value })); }
    async function save(e) { e.preventDefault(); setError(''); setMessage(''); setBusy(true); try {
        await api.post('/leaves', { ...form, employeeId: Number(form.employeeId) });
        setForm(blank);
        setMessage('Leave request submitted.');
        await load();
    }
    catch (e) {
        setError(e.message);
    }
    finally {
        setBusy(false);
    } }
    async function decide(id, status) { setError(''); setMessage(''); try {
        await api.patch(`/leaves/${id}/decision`, { status });
        setMessage(`Leave ${status.toLowerCase()}.`);
        await load();
    }
    catch (e) {
        setError(e.message);
    } }
    return <><div className="page-head"><div><p className="eyebrow">TIME OFF</p><h1>Leave requests</h1><p className="muted">Submit and review employee time off.</p></div></div><Notice error={error} message={message}/>{role !== 'DEMO' && <section className="panel"><h2>Submit a request</h2><form onSubmit={save}><div className="form-grid"><Field label="Employee"><select required value={form.employeeId} onChange={e => set('employeeId', e.target.value)}><option value="">Select employee</option>{employees.map(e => <option key={e.id} value={e.id}>{e.employeeCode} · {e.firstName} {e.lastName}</option>)}</select></Field><Field label="Start date"><input required type="date" value={form.startDate} onChange={e => set('startDate', e.target.value)}/></Field><Field label="End date"><input required type="date" min={form.startDate} value={form.endDate} onChange={e => set('endDate', e.target.value)}/></Field><Field label="Reason"><input required maxLength={250} value={form.reason} onChange={e => set('reason', e.target.value)}/></Field></div><button className="primary" disabled={busy}>Submit request</button></form></section>}<section className="panel">{items ? <><div className="table-scroll"><table><thead><tr><th>Employee</th><th>Start</th><th>End</th><th>Reason</th><th>Status</th>{role !== 'DEMO' && <th>Actions</th>}</tr></thead><tbody>{items.map(l => <tr key={l.id}><td>{l.employeeName}</td><td>{l.startDate}</td><td>{l.endDate}</td><td>{l.reason}</td><td><Status value={l.status}/></td>{role !== 'DEMO' && <td>{l.status === 'PENDING' && <div className="actions"><button className="text-button" onClick={() => decide(l.id, 'APPROVED')}>Approve</button><button className="text-button danger" onClick={() => decide(l.id, 'REJECTED')}>Reject</button></div>}</td>}</tr>)}</tbody></table></div>{!items.length && <Empty />}</> : !error && <p>Loading requests…</p>}</section></>;
}
