import React,{useEffect,useRef} from 'react';
export const hm=i=>i?new Date(i).toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'}):'–';
export const ago=i=>{ const m=Math.round((Date.now()-new Date(i))/60000); return m<1?'now':m<60?m+' min ago':m<1440?Math.round(m/60)+' h ago':new Date(i).toLocaleDateString(); };
export const label=s=>s.replace(/_/g,' ').toLowerCase().replace(/^./,c=>c.toUpperCase());
export function usePoll(fn,ms){ const f=useRef(fn); f.current=fn; useEffect(()=>{ f.current(); const t=setInterval(()=>f.current(),ms); return ()=>clearInterval(t); },[ms]); }
export const Chip=({tone='gray',children})=><span className={'chip '+tone}>{children}</span>;
export const Card=({title,right,children,className=''})=><div className={'card '+className}>{(title||right)&&<div className="ch"><h3>{title}</h3>{right}</div>}{children}</div>;
export const Stat=({label,value,sub,tone})=><div className="card stat"><div className="l">{label}</div><div className={'v '+(tone||'')}>{value}</div>{sub&&<div className="l">{sub}</div>}</div>;
export const Empty=({children})=><p className="mute empty">{children}</p>;
export function Donut({data}){ const tot=data.reduce((a,d)=>a+d.value,0); const r=54,c=2*Math.PI*r; let off=0;
  return <div className="donut"><svg width="150" height="150" viewBox="0 0 140 140"><circle cx="70" cy="70" r={r} fill="none" stroke="#e8eef5" strokeWidth="18"/>
    {data.filter(d=>d.value>0).map(d=>{ const len=d.value/tot*c; const el=<circle key={d.label} cx="70" cy="70" r={r} fill="none" stroke={d.color} strokeWidth="18" strokeDasharray={`${len} ${c-len}`} strokeDashoffset={-off} transform="rotate(-90 70 70)"/>; off+=len; return el; })}
    <text x="70" y="68" textAnchor="middle" fontSize="26" fontWeight="800" fill="#0f1f33">{tot}</text><text x="70" y="86" textAnchor="middle" fontSize="11" fill="#5b6b80">tasks today</text></svg>
    <ul>{data.map(d=><li key={d.label}><i style={{background:d.color}}/>{d.label}<b>{d.value}</b></li>)}</ul></div>; }
export function Bars({rows,color='#0e7c7b',unit='',empty='No data yet'}){ const max=Math.max(1,...rows.map(r=>r.value));
  if(!rows.length) return <Empty>{empty}</Empty>;
  return <div className="bars">{rows.map(r=><div key={r.label} className="brow"><span className="bl">{r.label}</span>
    <div className="bt"><div className="bf" style={{width:(r.value/max*100)+'%',background:r.light||color,opacity:r.done!=null?.28:1}}/>
    {r.done!=null&&<div className="bf" style={{width:(r.done/max*100)+'%',background:color}}/>}</div><b>{r.done!=null?`${r.done}/${r.value}`:r.value+unit}</b></div>)}</div>; }
export const TONE={PENDING:'gray',ASSIGNED:'blue',IN_PROGRESS:'amber',SUBMITTED:'purple',VERIFIED:'green',REJECTED:'red',OPEN:'red',IN_REVIEW:'amber',RESOLVED:'green',PRESENT:'green',ABSENT:'red',LEFT:'gray',AVAILABLE:'green',WORKING:'amber',BREAK:'blue'};
