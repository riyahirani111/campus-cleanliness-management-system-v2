import React,{useState} from 'react'; import {useNavigate} from 'react-router-dom'; import {api} from '../api';
import {Card,Stat,Donut,Bars,usePoll,label,Empty} from '../ui';
const COL={PENDING:'#94a3b8',ASSIGNED:'#3b82f6',IN_PROGRESS:'#f2a33a',SUBMITTED:'#8b5cf6',VERIFIED:'#4cc38a',REJECTED:'#e4572e'};
export default function Dashboard({user}){ const [s,setS]=useState(null); const [err,setErr]=useState(''); const nav=useNavigate();
  usePoll(()=>api('/stats').then(setS).catch(e=>setErr(e.message)),15000);
  if(err) return <div className="err">{err}</div>; if(!s) return <p className="mute">Loading…</p>;
  const d=Object.entries(s.statusCounts).map(([k,v])=>({label:label(k),value:v,color:COL[k]}));
  return <div><h1>Hello, {user.name} 👋</h1><p className="sub">Here is how today is going{user.role==='SUPERVISOR'?' on your floors':' across the campus'}.</p>
    <div className="grid g4"><Stat label="Staff present" value={s.present} sub={s.absent+' absent'} tone="teal"/><Stat label="Free right now" value={s.available} sub="can take new work"/>
      <Stat label="Waiting to be assigned" value={s.pending} sub={s.pending?'tap Tasks to assign':'all assigned'} tone={s.pending?'amber':'teal'}/>
      <Stat label="Overdue" value={s.overdue} sub={s.onTimePct==null?'no finished tasks yet':s.onTimePct+'% finished on time'} tone={s.overdue?'red':'teal'}/></div>
    <div className="grid g2 mt"><Card title="Task status today"><Donut data={d}/></Card>
      <Card title="Work per staff" right={<small className="mute">dark = done</small>}><Bars rows={s.perStaff.map(p=>({label:p.name,value:p.assigned,done:p.done}))} empty="Assign tasks to see this chart"/></Card>
      <Card title="Average minutes to clean (30 days)"><Bars rows={Object.entries(s.avgMinutes).map(([k,v])=>({label:label(k),value:Math.round(v)}))} unit=" min" color="#2b6cb0" empty="Appears after staff finish tasks"/></Card>
      <Card title="Complaints by category" right={<button className="btn ghost sm" onClick={()=>nav('/complaints')}>{s.openComplaints} open →</button>}>
        <Bars rows={Object.entries(s.complaintsByCategory).map(([k,v])=>({label:label(k),value:v}))} color="#e4572e" empty="No complaints"/></Card></div>
    <div className="row mt"><button className="btn primary" onClick={()=>nav('/tasks')}>Go to tasks</button><button className="btn" onClick={()=>nav('/staff')}>Staff attendance</button></div></div>; }
