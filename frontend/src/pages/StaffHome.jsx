import React,{useState} from 'react'; import {api} from '../api'; import {Card,Chip,usePoll,hm,label,TONE,Empty} from '../ui';
export default function StaffHome({user}){ const [t,setT]=useState(null); const [msg,setMsg]=useState('');
  const load=()=>api('/tasks/mine').then(setT).catch(e=>setMsg(e.message)); usePoll(load,15000);
  const up=(id,step)=>async e=>{ const fd=new FormData(); fd.append('photo',e.target.files[0]); try{ await api(`/tasks/${id}/${step}`,{method:'POST',form:fd}); setMsg(''); }catch(x){ setMsg('⚠ '+x.message);} load(); };
  if(!t) return <p className="mute">{msg||'Loading…'}</p>; const done=t.filter(x=>x.status==='SUBMITTED'||x.status==='VERIFIED').length;
  return <div><h1>My work today</h1><p className="sub">Hi {user.name}. {t.length?`${done} of ${t.length} finished.`:'No tasks yet.'}</p>{msg&&<div className="warn">{msg}</div>}
    {t.length>0&&<div className="mini big"><div style={{width:(done/t.length*100)+'%'}}/></div>}
    <div className="grid g2 mt">{t.map(x=><Card key={x.id}><div className="ch"><h3>{x.location}</h3><Chip tone={TONE[x.status]}>{label(x.status)}</Chip></div>
      <p className="mute">Finish by <b>{hm(x.deadline)}</b> · usually {x.expectedMin} min</p>
      {x.status==='REJECTED'&&<div className="warn">Redo: {x.remarks||'Cleaning did not pass.'}</div>}
      {(x.status==='ASSIGNED'||x.status==='REJECTED')&&<label className="btn primary full">📷 Take BEFORE photo and start<input hidden type="file" accept="image/*" capture="environment" onChange={up(x.id,'start')}/></label>}
      {x.status==='IN_PROGRESS'&&<label className="btn amber full">📷 Take AFTER photo and finish<input hidden type="file" accept="image/*" capture="environment" onChange={up(x.id,'submit')}/></label>}
      {x.status==='SUBMITTED'&&<p className="mute">Waiting for your supervisor to check.</p>}{x.status==='VERIFIED'&&<p>✅ Approved. {x.takenMin?`You took ${x.takenMin} min.`:''}</p>}</Card>)}</div>
    {!t.length&&<Empty>Your supervisor will assign work soon. You will get a notification 🔔.</Empty>}</div>; }
