import React, { useState } from 'react';
import Login from './pages/Login.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Employees from './pages/Employees.jsx';
import Departments from './pages/Departments.jsx';
import Leaves from './pages/Leaves.jsx';
const pages = { Dashboard, Employees, Departments, Leaves };
const icons = { Dashboard: '◫', Employees: '♙', Departments: '▦', Leaves: '◷' };
export default function App() {
    const [session, setSession] = useState(null);
    const [page, setPage] = useState('Dashboard');
    if (!session)
        return <Login onLogin={s => { setPage('Dashboard'); setSession(s); }}/>;
    const Page = pages[page];
    const { api, profile } = session;
    return <div className="shell"><aside className="sidebar"><div className="brand"><span className="mark">E</span> Clear EMS</div><p className="nav-label">WORKSPACE</p><nav aria-label="Main navigation">{Object.keys(pages).map(name => <button key={name} aria-current={name === page ? 'page' : undefined} className={name === page ? 'nav active' : 'nav'} onClick={() => setPage(name)}><span aria-hidden="true">{icons[name]}</span>{name === 'Leaves' ? 'Leave requests' : name}</button>)}</nav><div className="sidebar-bottom"><span>Clear EMS v1.0</span><small>Java · Spring Boot · React</small></div></aside><main className="workspace"><header className="topbar"><span className="muted">People operations / {page}</span><div className="actions"><span className="role">{profile.username} · {profile.role}</span><button className="secondary" onClick={() => setSession(null)}>Sign out</button></div></header><div className="content">{profile.role === 'DEMO' && <div className="demo-banner">Recruiter demo · Read-only · All employee data is fictional</div>}<Page key={page} api={api} role={profile.role}/></div></main></div>;
}
