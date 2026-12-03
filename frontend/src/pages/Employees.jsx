import React, { useEffect, useState } from 'react';
import { Empty, Field, Notice, Status, money } from '../components/Common.jsx';
const blank = { firstName: '', lastName: '', email: '', jobTitle: '', salary: '', joiningDate: '', departmentId: '', active: true };
export default function Employees({ api, role }) {
    const canWrite = role !== 'DEMO';
    const [data, setData] = useState(null);
    const [departments, setDepartments] = useState([]);
    const [search, setSearch] = useState('');
    const [department, setDepartment] = useState('');
    const [active, setActive] = useState('');
    const [sort, setSort] = useState('id');
    const [direction, setDirection] = useState('asc');
    const [page, setPage] = useState(0);
    const [refresh, setRefresh] = useState(0);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [form, setForm] = useState(null);
    const [editing, setEditing] = useState(null);
    const [busy, setBusy] = useState(false);
    useEffect(() => { api.get('/departments').then(setDepartments).catch(e => setError(e.message)); }, [api]);
    useEffect(() => {
        let ignore = false;
        const params = new URLSearchParams({ search, page, size: 8, sort, direction });
        if (department)
            params.set('departmentId', department);
        if (active)
            params.set('active', active);
        api.get(`/employees?${params}`).then(result => { if (!ignore) {
            setData(result);
            if (page > 0 && page >= result.totalPages)
                setPage(Math.max(0, result.totalPages - 1));
        } }).catch(e => { if (!ignore)
            setError(e.message); });
        return () => { ignore = true; };
    }, [api, search, department, active, page, sort, direction, refresh]);
    function open(employee) { setError(''); setEditing(employee?.id ?? null); setForm(employee ? { ...employee } : { ...blank }); }
    function set(key, value) { setForm(old => ({ ...old, [key]: value })); }
    async function save(e) { e.preventDefault(); setBusy(true); setError(''); setMessage(''); try {
        const payload = { firstName: form.firstName, lastName: form.lastName, email: form.email, jobTitle: form.jobTitle, salary: Number(form.salary), joiningDate: form.joiningDate, departmentId: Number(form.departmentId), active: form.active };
        if (editing)
            await api.put(`/employees/${editing}`, payload);
        else
            await api.post('/employees', payload);
        setForm(null);
        setMessage('Employee saved.');
        setRefresh(n => n + 1);
    }
    catch (e) {
        setError(e.message);
    }
    finally {
        setBusy(false);
    } }
    async function deactivate(employee) { if (!window.confirm(`Deactivate ${employee.firstName} ${employee.lastName}?`))
        return; setError(''); setMessage(''); try {
        await api.remove(`/employees/${employee.id}`);
        setMessage('Employee deactivated.');
        setRefresh(n => n + 1);
    }
    catch (e) {
        setError(e.message);
    } }
    return <><div className="page-head"><div><p className="eyebrow">PEOPLE</p><h1>Employees</h1><p className="muted">Search and manage employee records.</p></div>{canWrite && <button className="primary" onClick={() => open(null)}>+ Add employee</button>}</div><Notice error={error} message={message}/>{form && <section className="panel"><h2>{editing ? 'Edit employee' : 'New employee'}</h2><form onSubmit={save}><div className="form-grid">{[['First name', 'firstName'], ['Last name', 'lastName'], ['Email', 'email'], ['Job title', 'jobTitle'], ['Monthly salary (INR)', 'salary'], ['Joining date', 'joiningDate']].map(([label, key]) => <Field key={key} label={label}><input required type={key === 'email' ? 'email' : key === 'salary' ? 'number' : key === 'joiningDate' ? 'date' : 'text'} min={key === 'salary' ? 0 : undefined} step={key === 'salary' ? '0.01' : undefined} value={form[key]} onChange={e => set(key, e.target.value)}/></Field>)}<Field label="Department"><select required value={form.departmentId} onChange={e => set('departmentId', e.target.value)}><option value="">Select department</option>{departments.map(d => <option key={d.id} value={d.id}>{d.name}</option>)}</select></Field><Field label="Status"><select value={String(form.active)} onChange={e => set('active', e.target.value === 'true')}><option value="true">Active</option><option value="false">Inactive</option></select></Field></div><div className="actions"><button className="primary" disabled={busy}>Save employee</button><button type="button" className="secondary" onClick={() => setForm(null)}>Cancel</button></div></form></section>}
  <section className="panel"><div className="filters"><input aria-label="Search employees" placeholder="Search name, email or EMP ID" value={search} onChange={e => { setSearch(e.target.value); setPage(0); }}/><select aria-label="Filter department" value={department} onChange={e => { setDepartment(e.target.value); setPage(0); }}><option value="">All departments</option>{departments.map(d => <option key={d.id} value={d.id}>{d.name}</option>)}</select><select aria-label="Filter status" value={active} onChange={e => { setActive(e.target.value); setPage(0); }}><option value="">All statuses</option><option value="true">Active</option><option value="false">Inactive</option></select><select aria-label="Sort field" value={sort} onChange={e => { setSort(e.target.value); setPage(0); }}><option value="id">Employee ID</option><option value="firstName">First name</option><option value="salary">Salary</option><option value="joiningDate">Joining date</option></select><button className="secondary" onClick={() => { setDirection(d => d === 'asc' ? 'desc' : 'asc'); setPage(0); }}>{direction === 'asc' ? 'Ascending ↑' : 'Descending ↓'}</button></div>{data ? <><div className="table-scroll"><table><thead><tr>{['Employee ID', 'Employee', 'Department', 'Designation', 'Monthly salary', 'Status', ...(canWrite ? ['Actions'] : [])].map(h => <th key={h}>{h}</th>)}</tr></thead><tbody>{data.content.map(e => <tr key={e.id}><td className="code">{e.employeeCode}</td><td><strong>{e.firstName} {e.lastName}</strong><small>{e.email}</small></td><td>{e.departmentName}</td><td>{e.jobTitle}</td><td>{money(e.salary)}</td><td><Status value={e.active ? 'Active' : 'Inactive'}/></td>{canWrite && <td><div className="actions"><button className="text-button" onClick={() => open(e)}>Edit</button>{role === 'ADMIN' && e.active && <button className="text-button danger" onClick={() => deactivate(e)}>Deactivate</button>}</div></td>}</tr>)}</tbody></table></div>{!data.content.length && <Empty />}<div className="pagination"><span>{data.totalElements} records · Page {data.totalPages ? page + 1 : 0} of {data.totalPages}</span><div className="actions"><button className="secondary" disabled={page === 0} onClick={() => setPage(p => p - 1)}>Previous</button><button className="secondary" disabled={page + 1 >= data.totalPages} onClick={() => setPage(p => p + 1)}>Next</button></div></div></> : !error && <p>Loading employees…</p>}</section></>;
}
