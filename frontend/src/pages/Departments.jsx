import React, { useEffect, useState } from 'react';
import { Empty, Field, Notice } from '../components/Common.jsx';
export default function Departments({ api, role }) {
    const [items, setItems] = useState(null);
    const [name, setName] = useState('');
    const [id, setId] = useState(null);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [busy, setBusy] = useState(false);
    async function load() { try {
        setItems(await api.get('/departments'));
    }
    catch (e) {
        setError(e.message);
    } }
    useEffect(() => { load(); }, [api]);
    async function save(e) { e.preventDefault(); setError(''); setMessage(''); setBusy(true); try {
        if (id)
            await api.put(`/departments/${id}`, { name });
        else
            await api.post('/departments', { name });
        setId(null);
        setName('');
        setMessage('Department saved.');
        await load();
    }
    catch (e) {
        setError(e.message);
    }
    finally {
        setBusy(false);
    } }
    async function remove(d) { if (!window.confirm(`Delete ${d.name}?`))
        return; setError(''); setMessage(''); try {
        await api.remove(`/departments/${d.id}`);
        setMessage('Department deleted.');
        await load();
    }
    catch (e) {
        setError(e.message);
    } }
    return <><div className="page-head"><div><p className="eyebrow">ORGANIZATION</p><h1>Departments</h1><p className="muted">Teams and employee distribution.</p></div></div><Notice error={error} message={message}/>{role !== 'DEMO' && <section className="panel"><h2>{id ? 'Edit department' : 'Add department'}</h2><form className="inline-form" onSubmit={save}><Field label="Department name"><input required maxLength={80} value={name} onChange={e => setName(e.target.value)}/></Field><button className="primary" disabled={busy}>Save</button>{id && <button type="button" className="secondary" onClick={() => { setId(null); setName(''); }}>Cancel</button>}</form></section>}<section className="panel">{items ? <><div className="table-scroll"><table><thead><tr><th>Name</th><th>Employees</th>{role !== 'DEMO' && <th>Actions</th>}</tr></thead><tbody>{items.map(d => <tr key={d.id}><td><strong>{d.name}</strong></td><td>{d.employeeCount}</td>{role !== 'DEMO' && <td><div className="actions"><button className="text-button" onClick={() => { setId(d.id); setName(d.name); }}>Edit</button>{role === 'ADMIN' && <button className="text-button danger" onClick={() => remove(d)}>Delete</button>}</div></td>}</tr>)}</tbody></table></div>{!items.length && <Empty />}</> : !error && <p>Loading departments…</p>}</section></>;
}
