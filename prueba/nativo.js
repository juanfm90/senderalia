(()=>{const L=localStorage,g=()=>JSON.parse(L.mock||'{"on":false,"runs":[],"log":[]}'),s=x=>L.mock=JSON.stringify(x);
const pts=()=>{const m=g(),o=[];let n=0;for(const r of m.runs){const e=r.to||Date.now();for(let t=r.from;t<e;t+=40){n++;const a=n*3/111320;o.push([t,40.6329+a,-3.166+Math.sin(n/40)*4e-4,700+n*.05,6,75,null])}}return o};
window.SenderaliaNative={start(r){const m=g();if(r)m.runs=[],m.at=Date.now();if(!m.on)m.runs.push({from:Date.now()});m.on=true;m.log.push('start '+r);s(m)},
stop(){const m=g();if(m.on)m.runs.at(-1).to=Date.now();m.on=false;m.log.push('stop');s(m)},recording:()=>g().on,startedAt:()=>g().at,
read(f){const p=pts();return JSON.stringify({to:Math.min(p.length,f+500),rows:p.slice(f,f+500),more:p.length>f+500})},
save(n,t,b){window.__saved=[n,t,atob(b).length]},unrestricted:()=>false,batterySettings(){window.__bat=1}};window.__log=()=>g().log;window.__n=()=>pts().length})()