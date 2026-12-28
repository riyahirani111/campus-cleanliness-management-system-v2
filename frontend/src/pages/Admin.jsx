import React,{useState,useEffect} from 'react'; import {QRCodeSVG} from 'qrcode.react'; import {api} from '../api';
import {Card,Chip,usePoll,hm,label,TONE} from '../ui';
function SupAttendance(){ const [s,setS]=useState(null); const [msg,setMsg]=useState('');
  const load=()=>api('/attendance/supervisors-today').then(setS).catch(e=>setMsg(e.message)); usePoll(load,20000);
  const mark=async(id,w)=>{ try{ await api(`/attendance/${w}?userId=${id}`,{method:'POST'}); setMsg(''); }catch(e){ setMsg('⚠ '+e.message);} load(); };
  if(!s) return <p className="mute">Loading…</p>;
  return <div className="card tw"><table><thead><tr><th>Supervisor</th><th>Floors in charge</th><th>Attendance</th><th>In</th><th>Out</th><th></th></tr></thead><tbody>
    {s.map(x=><tr key={x.id}><td><b>{x.name}</b></td><td>{x.zones.length?x.zones.map(z=><Chip key={z} tone="blue">{z}</Chip>):<span className="mute">none</span>}</td><td><Chip tone={TONE[x.status]}>{label(x.status)}</Chip></td><td>{hm(x.checkIn)}</td><td>{hm(x.checkOut)}</td>
      <td>{x.status!=='PRESENT'?<button className="btn sm primary" onClick={()=>mark(x.id,'check-in')}>Present</button>:<button className="btn sm" onClick={()=>mark(x.id,'check-out')}>Mark left</button>}</td></tr>)}</tbody></table>{msg&&<div className="warn">{msg}</div>}</div>; }
function Zones(){ const [z,setZ]=useState([]); const [sups,setSups]=useState([]); const [msg,setMsg]=useState('');
  const load=()=>{ api('/zones').then(setZ); api('/users').then(u=>setSups(u.filter(x=>x.role==='SUPERVISOR'))); }; useEffect(load,[]);
  const set=async(b,f,id)=>{ try{ await api(`/zones?block=${b}&floor=${f}${id?'&supervisorId='+id:''}`,{method:'PUT'}); setMsg('✓ Saved'); }catch(e){ setMsg('⚠ '+e.message);} load(); };
  const cell=(b,f)=>{ const x=z.find(q=>q.block===b&&q.floor===f)||{}; return <td key={b}><select value={x.supervisorId||''} onChange={e=>set(b,f,e.target.value)}><option value="">— nobody —</option>{sups.map(s=><option key={s.id} value={s.id}>{s.name}</option>)}</select></td>; };
  return <div><p className="mute">One supervisor per floor of each block. They get that floor’s complaints and verification requests.</p>{msg&&<div className="note">{msg}</div>}
    <div className="card tw"><table><thead><tr><th></th>{[1,2,3].map(b=><th key={b}>Block {b}</th>)}</tr></thead><tbody>{[0,1,2,3].map(f=><tr key={f}><td><b>{f===0?'Ground floor':'Floor '+f}</b></td>{[1,2,3].map(b=>cell(b,f))}</tr>)}</tbody></table></div></div>; }
function Users(){ const [u,setU]=useState([]); const [f,setF]=useState({name:'',email:'',password:'',role:'STAFF'}); const [msg,setMsg]=useState('');
  const load=()=>api('/users').then(setU); useEffect(load,[]); const set=k=>e=>setF({...f,[k]:e.target.value});
  const editEmail=async x=>{ const em=window.prompt('New email for '+x.name+' (they will log in with it)',x.email); if(!em||em===x.email) return;
    try{ await api(`/admin/users/${x.id}/email?email=${encodeURIComponent(em)}`,{method:'PUT'}); setMsg('✓ Email updated'); }catch(e){ setMsg('⚠ '+e.message); } load(); };
  const testMail=async()=>{ const to=window.prompt('Send a test email to:'); if(!to) return; try{ const r=await api('/admin/test-email?to='+encodeURIComponent(to),{method:'POST'}); setMsg((r.ok?'✓ ':'⚠ ')+r.message); }catch(e){ setMsg('⚠ '+e.message); } };
  const add=async e=>{ e.preventDefault(); try{ await api('/admin/users',{method:'POST',body:f}); setMsg('✓ Account created'); setF({name:'',email:'',password:'',role:f.role}); }catch(x){ setMsg('⚠ '+x.message);} load(); };
  return <div className="grid g2"><Card title="Add a staff member or supervisor"><form className="form" onSubmit={add}><input placeholder="Full name" required value={f.name} onChange={set('name')}/><input type="email" placeholder="Email" required value={f.email} onChange={set('email')}/>
    <input type="password" placeholder="Password (8+ characters)" required minLength={8} value={f.password} onChange={set('password')}/><select value={f.role} onChange={set('role')}><option value="STAFF">Staff</option><option value="SUPERVISOR">Supervisor</option></select>
    <button className="btn primary">Create account</button>{msg&&<div className="note">{msg}</div>}</form></Card>
    <Card title={`People (${u.length})`} right={<button className="btn sm" onClick={testMail}>✉ Send test email</button>}><div className="list">{u.map(x=><div key={x.id} className="li"><b>{x.name}</b><Chip tone={x.role==='SUPERVISOR'?'purple':'blue'}>{label(x.role)}</Chip><small className="mute">{x.email}</small><button className="btn sm ghost" onClick={()=>editEmail(x)}>Edit email</button></div>)}</div></Card></div>; }
function QR(){ const [l,setL]=useState([]); useEffect(()=>{ api('/locations').then(setL); },[]);
  return <div><div className="row"><p className="mute">Print these and stick one at each place. Scanning opens that place’s complaint form.</p><button className="btn" onClick={()=>window.print()}>🖨 Print</button></div>
    <div className="qrs">{l.map(x=><div className="qr card" key={x.id}><QRCodeSVG value={`${location.origin}/complaint?loc=${x.id}`} size={92}/><b>{x.name}</b><small className="mute">B{x.block} · {x.floor===0?'Ground':'F'+x.floor}</small></div>)}</div></div>; }
export default function Admin(){ const [t,setT]=useState('att'); const tabs=[['att','Supervisor attendance'],['zones','Floors and supervisors'],['users','People'],['qr','QR codes']];
  return <div><h1>Admin</h1><p className="sub">Attendance, floor ownership, accounts and QR codes.</p><div className="chips">{tabs.map(x=><button key={x[0]} className={'pill '+(t===x[0]?'on':'')} onClick={()=>setT(x[0])}>{x[1]}</button>)}</div>
    <div className="mt">{t==='att'&&<SupAttendance/>}{t==='zones'&&<Zones/>}{t==='users'&&<Users/>}{t==='qr'&&<QR/>}</div></div>; }
