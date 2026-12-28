import React,{useState} from 'react'; import {api} from '../api';
import {Card,Chip,Stat,usePoll,hm,label,TONE} from '../ui';
export default function Staff(){ const [s,setS]=useState(null); const [msg,setMsg]=useState('');
  const load=()=>api('/attendance/staff-today').then(setS).catch(e=>setMsg(e.message)); usePoll(load,15000);
  const mark=async(id,w)=>{ try{ await api(`/attendance/${w}?userId=${id}`,{method:'POST'}); setMsg(''); }catch(e){ setMsg('⚠ '+e.message); } load(); };
  if(!s) return <p className="mute">Loading…</p>; const n=k=>s.filter(x=>x.attendance===k).length;
  return <div><h1>Staff attendance</h1><p className="sub">Mark who is in today. Only present staff can be given work.</p>
    <div className="grid g3"><Stat label="Present" value={n('PRESENT')} tone="teal"/><Stat label="Absent" value={n('ABSENT')} tone="red"/><Stat label="Left for the day" value={n('LEFT')}/></div>
    {msg&&<div className="warn mt">{msg}</div>}
    <div className="card mt tw"><table><thead><tr><th>Name</th><th>Attendance</th><th>In</th><th>Out</th><th>Right now</th><th>Today’s work</th><th></th></tr></thead><tbody>
      {s.map(x=><tr key={x.id}><td><b>{x.name}</b></td><td><Chip tone={TONE[x.attendance]}>{label(x.attendance)}</Chip></td><td>{hm(x.checkIn)}</td><td>{hm(x.checkOut)}</td>
        <td>{x.attendance==='PRESENT'?<Chip tone={TONE[x.state]}>{label(x.state)}{x.state==='BREAK'?' until '+hm(x.breakUntil):''}</Chip>:'–'}</td>
        <td>{x.total?<div className="mini"><div style={{width:(x.done/x.total*100)+'%'}}/></div>:''}<small className="mute">{x.done}/{x.total} done</small></td>
        <td className="row">{x.attendance!=='PRESENT'?<button className="btn sm primary" onClick={()=>mark(x.id,'check-in')}>Present</button>:<button className="btn sm" onClick={()=>mark(x.id,'check-out')}>Mark left</button>}</td></tr>)}</tbody></table></div></div>; }
