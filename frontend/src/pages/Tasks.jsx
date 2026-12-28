import React,{useState} from 'react'; import {api} from '../api';
import {Card,Chip,usePoll,hm,label,TONE,Empty} from '../ui';
const FILTERS=[['ALL','All'],['PENDING','To assign'],['ASSIGNED','Assigned'],['IN_PROGRESS','Working'],['SUBMITTED','To verify'],['VERIFIED','Done'],['REJECTED','Redo']];
const PRESETS=[['12:00','12 PM'],['13:00','1 PM'],['14:00','2 PM'],['16:00','4 PM']];
export default function Tasks(){ const [tasks,setTasks]=useState(null); const [staff,setStaff]=useState([]); const [by,setBy]=useState('14:00'); const [f,setF]=useState('ALL'); const [msg,setMsg]=useState(''); const [busy,setBusy]=useState(false);
  const load=async()=>{ try{ const [t,s]=await Promise.all([api('/tasks/today'),api('/attendance/staff-today')]); setTasks(t); setStaff(s); }catch(e){ setMsg('⚠ '+e.message); } };
  usePoll(load,15000);
  const dl=()=>`${new Date().toLocaleDateString('en-CA')}T${by}`;
  const run=async(fn,ok)=>{ setBusy(true); try{ const r=await fn(); setMsg('✓ '+ok(r)); }catch(e){ setMsg('⚠ '+e.message); } setBusy(false); load(); };
  const present=staff.filter(s=>s.attendance==='PRESENT');
  if(!tasks) return <p className="mute">Loading…</p>;
  const pending=tasks.filter(t=>t.status==='PENDING').length; const shown=tasks.filter(t=>f==='ALL'||t.status===f);
  return <div><h1>Tasks</h1><p className="sub">Pick a finish time, then let the system assign everything, or assign one by one.</p>
    <Card><div className="plan"><div><b>1. Finish by</b><div className="chips">{PRESETS.map(p=><button key={p[0]} className={'pill '+(by===p[0]?'on':'')} onClick={()=>setBy(p[0])}>{p[1]}</button>)}
        <input type="time" value={by} onChange={e=>setBy(e.target.value)}/></div></div>
      <div><b>2. Assign</b><div className="chips"><button className="btn primary" disabled={busy||!pending||!present.length} onClick={()=>run(()=>api('/tasks/auto-assign?deadline='+dl(),{method:'POST'}),r=>`${r.assigned} tasks assigned${r.extra?`, ${r.extra} count as extra work`:''}`)}>⚡ Auto-assign {pending} waiting</button>
        <button className="btn" disabled={busy} onClick={()=>run(()=>api('/tasks/copy-yesterday?deadline='+dl(),{method:'POST'}),r=>`${r.assigned} tasks copied from yesterday`)}>Repeat yesterday</button>
        <button className="btn" disabled={busy} onClick={()=>run(()=>api('/tasks/email-plans',{method:'POST'}),r=>r.staff+' staff emailed their work for today')}>✉ Email work plans</button>
        <button className="btn ghost" disabled={busy} onClick={()=>window.confirm('Put all not-yet-started tasks back to waiting?')&&run(()=>api('/tasks/reset-today',{method:'POST'}),r=>`${r.reset} tasks reset`)}>Reset</button></div></div></div>
      {!present.length&&<div className="warn">No staff are marked present yet. Open <b>Staff</b> and tap Present first.</div>}{msg&&<div className="note">{msg}</div>}</Card>
    <div className="chips mt">{FILTERS.map(x=><button key={x[0]} className={'pill '+(f===x[0]?'on':'')} onClick={()=>setF(x[0])}>{x[1]} <b>{x[0]==='ALL'?tasks.length:tasks.filter(t=>t.status===x[0]).length}</b></button>)}</div>
    {tasks.length===0?<Card className="mt"><Empty>No tasks yet today.</Empty><button className="btn primary" onClick={()=>run(()=>api('/tasks/generate',{method:'POST'}),()=>'Task list created')}>Create today’s task list</button></Card>:
    <div className="card mt tw"><table><thead><tr><th>Place</th><th>Staff</th><th>Status</th><th>Assigned</th><th>Deadline</th><th>Started</th><th>Finished</th><th>Time taken</th><th>Check</th></tr></thead><tbody>
      {shown.map(t=><tr key={t.id}><td><b>{t.location}</b><div className="mute sm">Block {t.block} · {t.floor===0?'Ground':'Floor '+t.floor} · est {t.expectedMin} min</div></td>
        <td>{t.status==='PENDING'||t.status==='ASSIGNED'?<select value={t.staffId||''} onChange={e=>e.target.value&&run(()=>api(`/tasks/${t.id}/assign`,{method:'POST',body:{staffId:+e.target.value,deadline:dl()}}),()=>'Assigned')}>
            <option value="">{t.staff?t.staff:'Choose staff…'}</option>{present.map(s=><option key={s.id} value={s.id}>{s.name} · {label(s.state)} · {s.total} tasks</option>)}</select>:t.staff}{t.extra&&<Chip tone="amber">extra</Chip>}</td>
        <td><Chip tone={TONE[t.status]}>{label(t.status)}</Chip></td><td>{hm(t.assignedAt)}</td><td>{hm(t.deadline)}</td><td>{hm(t.startedAt)}</td><td>{hm(t.submittedAt)}</td>
        <td>{t.takenMin?<b>{t.takenMin} min</b>:'–'}{t.onTime!=null&&<div><Chip tone={t.onTime?'green':'red'}>{t.onTime?'on time':'late'}</Chip></div>}</td>
        <td>{t.beforePhoto&&<a href={'/uploads/'+t.beforePhoto} target="_blank" rel="noreferrer">before</a>} {t.afterPhoto&&<a href={'/uploads/'+t.afterPhoto} target="_blank" rel="noreferrer">after</a>}
          {t.status==='SUBMITTED'&&<div className="row"><button className="btn sm primary" onClick={()=>run(()=>api(`/tasks/${t.id}/verify`,{method:'POST',body:{good:true,remarks:''}}),()=>'Approved')}>Good</button>
            <button className="btn sm" onClick={()=>{const r=window.prompt('What should be redone?','');if(r!==null)run(()=>api(`/tasks/${t.id}/verify`,{method:'POST',body:{good:false,remarks:r}}),()=>'Sent back');}}>Redo</button></div>}</td></tr>)}
      {!shown.length&&<tr><td colSpan="9"><Empty>Nothing here.</Empty></td></tr>}</tbody></table></div>}</div>; }
