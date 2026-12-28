import React,{useState} from 'react'; import {useNavigate,Link} from 'react-router-dom'; import {api,auth} from '../api';
export default function Login({mode}){ const nav=useNavigate(); const [f,setF]=useState({name:'',email:'',password:'',role:'STUDENT'}); const [err,setErr]=useState(''); const [busy,setBusy]=useState(false);
  const set=k=>e=>setF({...f,[k]:e.target.value});
  const go=async e=>{ e.preventDefault(); setBusy(true); setErr(''); try{ const r=await api('/auth/'+mode,{method:'POST',body:f}); auth.set(r);
    nav(new URLSearchParams(location.search).get('next')||'/'); }catch(x){ setErr(x.message); } setBusy(false); };
  return <div className="login"><div className="hero"><div className="logo">🧹</div><h1>Campus Cleanliness</h1><p>Daily cleaning tasks, photo proof and QR complaints for every block and floor.</p>
    <ul><li>Supervisors for every floor</li><li>Live notifications</li><li>Scan, report, resolved</li></ul></div>
    <form className="card lf" onSubmit={go}><h2>{mode==='login'?'Welcome back':'Create account'}</h2><p className="mute">{mode==='login'?'Log in to continue':'For students and teachers'}</p>
      {mode==='signup'&&<><label>Full name<input required onChange={set('name')}/></label><label>I am a<select onChange={set('role')}><option value="STUDENT">Student</option><option value="TEACHER">Teacher</option></select></label></>}
      <label>Email<input type="email" required onChange={set('email')}/></label><label>Password<input type="password" required minLength={mode==='signup'?8:1} onChange={set('password')}/></label>
      {err&&<div className="err">{err}</div>}<button className="btn primary" disabled={busy}>{busy?'Please wait…':mode==='login'?'Log in':'Sign up'}</button>
      <Link to={mode==='login'?'/signup':'/login'}>{mode==='login'?'New here? Create an account':'Already have an account? Log in'}</Link></form></div>; }
