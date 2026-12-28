export const auth={get:()=>JSON.parse(localStorage.getItem('auth')||'null'),set:v=>localStorage.setItem('auth',JSON.stringify(v)),clear:()=>localStorage.removeItem('auth')};
export async function api(path,{method='GET',body,form}={}){
  const h={}; const a=auth.get(); if(a) h.Authorization='Bearer '+a.token; if(body) h['Content-Type']='application/json';
  const r=await fetch('/api'+path,{method,headers:h,body:form||(body?JSON.stringify(body):undefined)});
  const text=await r.text();
  if(!r.ok){ let m=text; try{ m=JSON.parse(text).message||text }catch{}
    if(r.status===401){ auth.clear(); location.href='/login'; }
    throw new Error(m||('Error '+r.status)); }
  return text?JSON.parse(text):null; }
