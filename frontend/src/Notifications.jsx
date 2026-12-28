import React,{useState} from 'react';
import {api} from './api'; import {usePoll,ago} from './ui';
const ICON={TASK:'🧹',DEADLINE:'⏰',OVERDUE:'🚨',REVIEW:'📷',VERIFIED:'✅',REDO:'🔁',COMPLAINT:'📣',ZONE:'📍'};
export default function Notifications(){ const [d,setD]=useState({unread:0,items:[]}); const [open,setOpen]=useState(false);
  const load=()=>api('/notifications').then(setD).catch(()=>{}); usePoll(load,15000);
  const toggle=async()=>{ const o=!open; setOpen(o); if(o&&d.unread>0){ await api('/notifications/read-all',{method:'POST'}); setTimeout(load,800); } };
  return <div className="bell"><button className="btn ghost" onClick={toggle} aria-label="Notifications">🔔{d.unread>0&&<span className="badge">{d.unread}</span>}</button>
    {open&&<div className="drop"><div className="dh">Notifications</div>{d.items.length===0&&<p className="mute empty">Nothing yet</p>}
      {d.items.map(n=><div key={n.id} className={'ni '+(n.seen?'':'new')}><span>{ICON[n.type]||'🔔'}</span><div><b>{n.title}</b><div className="mute">{n.message}</div><small className="mute">{ago(n.createdAt)}</small></div></div>)}</div>}</div>; }
