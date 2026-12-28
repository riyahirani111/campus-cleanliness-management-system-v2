import React,{useState} from 'react'; import {api} from '../api'; import {Card,Chip,usePoll,ago,label,TONE,Empty} from '../ui';
export default function Complaints({user}){ const [list,setList]=useState(null); const [f,setF]=useState('OPEN'); const [msg,setMsg]=useState('');
  const load=()=>api('/complaints').then(setList).catch(e=>setMsg(e.message)); usePoll(load,20000);
  const set=async(id,status)=>{ const note=status==='RESOLVED'?window.prompt('Note for the reporter (optional)',''):''; if(note===null) return;
    try{ await api(`/complaints/${id}?status=${status}&note=${encodeURIComponent(note)}`,{method:'PUT'}); }catch(e){ setMsg('⚠ '+e.message); } load(); };
  if(!list) return <p className="mute">{msg||'Loading…'}</p>; const shown=list.filter(c=>f==='ALL'||c.status===f);
  return <div><h1>Complaints</h1><p className="sub">{user.role==='ADMIN'?'All complaints from the campus.':'Complaints from your floors arrive here automatically.'}</p>
    <div className="chips">{['OPEN','IN_REVIEW','RESOLVED','ALL'].map(x=><button key={x} className={'pill '+(f===x?'on':'')} onClick={()=>setF(x)}>{label(x)} <b>{x==='ALL'?list.length:list.filter(c=>c.status===x).length}</b></button>)}</div>
    {msg&&<div className="warn mt">{msg}</div>}
    <div className="grid g2 mt">{shown.map(c=><Card key={c.id}><div className="ch"><h3>{c.location}</h3><Chip tone={TONE[c.status]}>{label(c.status)}</Chip></div>
      <div className="chips"><Chip tone="blue">{label(c.category)}</Chip><small className="mute">Block {c.block} · {c.floor===0?'Ground':'Floor '+c.floor} · {ago(c.createdAt)}</small></div>
      <p>{c.description}</p><small className="mute">By {c.reporter}{c.supervisor?` · Supervisor: ${c.supervisor}`:''}</small>{c.photo&&<div><a href={'/uploads/'+c.photo} target="_blank" rel="noreferrer">View photo</a></div>}
      {c.note&&<div className="note">Note: {c.note}</div>}
      {c.status!=='RESOLVED'&&<div className="row mt">{c.status==='OPEN'&&<button className="btn sm" onClick={()=>set(c.id,'IN_REVIEW')}>Start review</button>}<button className="btn sm primary" onClick={()=>set(c.id,'RESOLVED')}>Mark resolved</button></div>}</Card>)}</div>
    {!shown.length&&<Empty>No complaints here.</Empty>}</div>; }
