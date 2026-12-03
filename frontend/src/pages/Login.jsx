import React, { useState } from 'react';
import { createApi } from '../services/api.js';
import { Field, Notice } from '../components/Common.jsx';
export default function Login({ onLogin }) {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [busy, setBusy] = useState(false);
    async function login(user, pass) {
        setError('');
        setBusy(true);
        try {
            const api = createApi(user, pass);
            const profile = await api.get('/auth/me');
            onLogin({ api, profile });
        }
        catch (e) {
            setError(e.message);
        }
        finally {
            setBusy(false);
        }
    }
    return <main className="login"><section className="login-intro"><div className="brand"><span className="mark">E</span> Clear EMS</div><div><p className="eyebrow">PEOPLE OPERATIONS / PORTFOLIO</p><h1>People management,<br />made clear.</h1><p>One workspace for employee records, departments and leave requests. Built with Java, Spring Boot and React.</p></div><small>Fictional demonstration data only</small></section><section className="login-panel"><form className="login-form" onSubmit={e => { e.preventDefault(); login(username, password); }}><p className="eyebrow">WELCOME</p><h2>Sign in to your workspace</h2><p className="muted">Use your local account or explore the read-only demo.</p><Notice error={error}/><Field label="Username"><input autoComplete="username" required value={username} onChange={e => setUsername(e.target.value)}/></Field><Field label="Password"><input type="password" autoComplete="current-password" required value={password} onChange={e => setPassword(e.target.value)}/></Field><button className="primary" disabled={busy}>{busy ? 'Connecting…' : 'Sign in'}</button><button type="button" className="secondary" disabled={busy} onClick={() => login('demo', 'demo-view')}>Explore recruiter demo →</button></form></section></main>;
}
