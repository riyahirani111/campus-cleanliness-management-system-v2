import React,{useState,useEffect} from 'react'; import {useSearchParams,Navigate,useNavigate} from 'react-router-dom'; import {api,auth} from '../api'; import {Card,Chip,ago,label,TONE,Empty} from '../ui';
export function Report(){ const nav = useNavigate();
  const [submitted, setSubmitted] = useState(false);const [q]=useSearchParams(); const locId=q.get('loc'); const [loc,setLoc]=useState(null); const [msg,setMsg]=useState(''); const [busy,setBusy]=useState(false);
  useEffect(()=>{ locId&&api('/locations/'+locId).then(setLoc).catch(()=>{}); },[locId]);
  if(!auth.get()) return <Navigate to={'/login?next='+encodeURIComponent('/complaint?loc='+locId)}/>;
  const submit=async e=>{ e.preventDefault(); setBusy(true); const fd=new FormData(e.target); fd.append('locationId',locId);
    try {
      await api('/complaints', {method:'POST', form:fd});
      setMsg('✓ Complaint registered successfully! Thank you.');
      setSubmitted(true);
      e.target.reset();
    } catch(x){ setMsg('⚠ '+x.message);} setBusy(false); };
  return <div className="page narrow"><Card title="Report an issue"><p className="mute">{loc?<>Location: <b>{loc.name}</b> (Block {loc.block}, {loc.floor===0?'Ground floor':'Floor '+loc.floor})</>:'Scan a QR code at the place of the problem.'}</p>
    <form className="form" onSubmit={submit}><label>What is the problem about?<select name="category">{['WATER_HYGIENE','FOOD_HYGIENE','CLEANLINESS','FAN_LIGHT','LAB_HARDWARE','OTHER'].map(c=><option key={c} value={c}>{label(c)}</option>)}</select></label>
      <label>Describe it<textarea name="description" required rows="4"/></label><label>Photo (optional)<input type="file" name="photo" accept="image/*" capture="environment"/></label>
      <button className="btn primary" disabled={busy||!locId}>{busy?'Sending…':'Send complaint'}</button>{msg && <div className="note">{msg}</div>}

      {submitted && (
          <button
              type="button"
              className="btn primary"
              onClick={() => nav('/')}
              style={{marginTop: '15px', width: '100%'}}
          >
            ← Go Back to Home
          </button>
      )}</form></Card></div>; }
export function CitizenHome({user}){ const [l,setL]=useState(null); useEffect(()=>{ api('/complaints/mine').then(setL); },[]);
  return <div><h1>Hi {user.name}</h1><p className="sub">See something dirty or broken? Scan the QR code on the nearest door or wall to report it.</p>
    <Card title="My complaints">{!l?<p className="mute">Loading…</p>:!l.length?<Empty>You have not reported anything yet.</Empty>:l.map(c=><div key={c.id} className="li wide"><div><b>{c.location}</b> <Chip tone="blue">{label(c.category)}</Chip><div className="mute">{c.description}</div><small className="mute">{ago(c.createdAt)}{c.note?' · '+c.note:''}</small></div><Chip tone={TONE[c.status]}>{label(c.status)}</Chip></div>)}</Card></div>; }
