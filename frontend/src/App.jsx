import React from 'react';
import {Routes,Route,Navigate,NavLink,useNavigate,useLocation} from 'react-router-dom'; import {auth} from './api';
import Login from './pages/Login'; import Dashboard from './pages/Dashboard'; import Tasks from './pages/Tasks'; import Staff from './pages/Staff';
import Complaints from './pages/Complaints'; import Admin from './pages/Admin'; import StaffHome from './pages/StaffHome'; import {Report,CitizenHome} from './pages/Citizen'; import Notifications from './Notifications';
const NAV={ADMIN:[['/','📊','Dashboard'],['/tasks','🧹','Tasks'],['/staff','🧑‍🔧','Staff'],['/complaints','📣','Complaints'],['/admin','⚙️','Admin']],
  SUPERVISOR:[['/','📊','Dashboard'],['/tasks','🧹','Tasks'],['/staff','🧑‍🔧','Staff'],['/complaints','📣','Complaints']],
  STAFF:[['/','🧹','My work']],STUDENT:[['/','📣','My complaints']],TEACHER:[['/','📣','My complaints']]};
function Shell({user,children}){ const nav=useNavigate(); const items=NAV[user.role]||[];
  return <div className="shell"><aside className="side"><div className="brand">🧹 <span>Campus Clean</span></div><nav className="nav">{items.map(i=><NavLink key={i[0]} to={i[0]} end={i[0]==='/'}><span>{i[1]}</span><em>{i[2]}</em></NavLink>)}</nav></aside>
    <div className="main"><header className="top"><div><b>{user.name}</b> <span className="role">{user.role.toLowerCase()}</span></div><div className="row"><Notifications/><button className="btn ghost" onClick={()=>{auth.clear();nav('/login');}}>Log out</button></div></header>
    <main className="page">{children}</main></div></div>; }
export default function App(){ const location = useLocation();const user=auth.get(); const home=()=>{ if(!user) return <Navigate to="/login"/>; const r=user.role;
    return <Shell user={user}>{r==='ADMIN'||r==='SUPERVISOR'?<Dashboard user={user}/>:r==='STAFF'?<StaffHome user={user}/>:<CitizenHome user={user}/>}</Shell>; };
  const guard=(el,roles)=>!user?<Navigate to="/login"/>:roles.includes(user.role)?<Shell user={user}>{el}</Shell>:<Navigate to="/"/>; const AS=['ADMIN','SUPERVISOR'];
  return <Routes><Route path="/" element={home()}/><Route path="/login" element={<Login mode="login"/>}/><Route path="/signup" element={<Login mode="signup"/>}/>
    <Route path="/complaint" element={<Report/>}/><Route path="/tasks" element={guard(<Tasks/>,AS)}/><Route path="/staff" element={guard(<Staff/>,AS)}/>
    <Route path="/complaints" element={guard(<Complaints user={user||{}}/>,AS)}/><Route path="/admin" element={guard(<Admin/>,['ADMIN'])}/></Routes>; }
