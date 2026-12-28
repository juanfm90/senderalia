import asyncio, http.server, threading, functools, json
from playwright.async_api import async_playwright
s=open('index.html').read()
def r(a,b):
    global s
    assert s.count(a)>=1,a[:60]; s=s.replace(a,b,1)
r("  if (R3 && !$('three').hidden) R3.frame(tour);","  if (R3 && !$('three').hidden && !window.__stop) R3.frame(tour);")
r("const COLORS = ['#ffd100', '#ff8a00', '#ee2b3b', '#a3155f']","const COLORS = ['#ffe3b3', '#ffb08a', '#f2668b', '#8f5bff']")
r("const LIVE = '#ff5a1f'","const LIVE = '#ff7d6b'")
s=s.replace("'#c8102e'","'#e0366f'")
i=s.rindex("}\n</script>")
s=s[:i]+"window.__r=()=>R3;window.__m=()=>map;window.__A=()=>A;window.__f=v=>{f=v;show()};window.__play=v=>{playing=v};window.__T=(g,d)=>{T.segs=g;T.dist=d;drawTrack()};\n"+s[i:]
s=s.replace('</style>\n</head>','body.cap :is(#panel,.over,#note,#cred,#mcred,.maplibregl-marker.tag){display:none!important}\n</style>\n</head>',1)
open('cap.html','w').write(s)
class H(http.server.SimpleHTTPRequestHandler):
    def log_message(self,*a):pass
threading.Thread(target=http.server.ThreadingHTTPServer(('',8765),H).serve_forever,daemon=True).start()
U='http://localhost:8765/cap.html'
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    async def page(w,h):
        c=await b.new_context(viewport={'width':w,'height':h},device_scale_factor=2,has_touch=True,is_mobile=True,permissions=['geolocation'],geolocation={'latitude':40.63294,'longitude':-3.16606,'accuracy':5},locale='es-ES')
        g=await c.new_page();g.on('pageerror',lambda e:print('ERR',str(e)[:300]));await g.goto(U);await g.wait_for_timeout(2500);return c,g
    idle="new Promise(r=>{const m=%s;let n=0;const t=setInterval(()=>{if(m.areTilesLoaded()&&++n>6||(++window.__n>120)){clearInterval(t);r()}},500);window.__n=0})"
    for sim in('hueva','penalara'):
        c,g=await page(390,600);await g.click(f'[data-sim={sim}]');await g.wait_for_selector('#mode:not([hidden])',timeout=180000);await g.wait_for_timeout(3000)
        await g.evaluate("document.body.classList.add('cap')");await g.wait_for_timeout(1500);await g.evaluate(idle%'__r().cam().map')
        await g.screenshot(path=f'capturas/{sim}-entera.jpg',type='jpeg',quality=84);print(sim,await g.evaluate("JSON.stringify({a:__r().cam().az,z:__r().cam().z})"))
        await g.evaluate("window.__stop=1")
        for n,k,z,pt,db,dy in((1,.9,14.2,66,0,40),(2,.93,14.8,72,25,60),(3,.7,13.4,68,0,60),(4,.96,14.0,74,-30,80)):
            await g.evaluate("([k,z,pt,db,dy])=>{const a=__A(),P=a.P[Math.round((a.P.length-1)*k)],m=__r().cam().map;m.jumpTo({center:[P.lo,P.la],zoom:z,pitch:pt,bearing:__r().cam().az+db,padding:{top:dy*2,bottom:0,left:0,right:0}})}",[k,z,pt,db,dy]);await g.wait_for_timeout(800);await g.evaluate(idle%'__r().cam().map');await g.screenshot(path=f'capturas/{sim}-cerca{n}.jpg',type='jpeg',quality=84)
            await g.evaluate("__r().cam().map.setPadding({top:0,bottom:0,left:0,right:0})")
        await c.close()
    # repetición, tal como la hace la app
    c,g=await page(390,844);await g.click('[data-sim=hueva]');await g.wait_for_selector('#mode:not([hidden])',timeout=180000);await g.wait_for_timeout(2500);await g.click('#again')
    for n,k in((1,.45),(2,.8),(3,.91)):
        for _ in range(400):
            v=float(await g.get_attribute('#prof','aria-valuenow'))/100
            if v>=k:break
            await g.wait_for_timeout(100)
        await g.click('#play');await g.evaluate("document.body.classList.add('cap')");await g.wait_for_timeout(3500);await g.evaluate(idle%'__r().cam().map');await g.screenshot(path=f'capturas/repite{n}.jpg',type='jpeg',quality=84);print('repite',k,v)
        await g.evaluate("document.body.classList.remove('cap')");await g.click('#play')
    await c.close()
    # grabando, con el mapa que sigue tu avance
    c,g=await page(390,844);P=await g.evaluate("JSON.parse(document.getElementById('simdata').textContent)[0].pts")
    n=int(len(P)*.63);await g.click('#start');await g.wait_for_timeout(1500)
    await g.evaluate("([P])=>{const t=Date.now()-3984000,g=P.map((p,i)=>[p[0],p[1],p[2],t+i*10000]);__T([g],4820)}",[P[:n]])
    for i in range(n,n+7):
        await c.set_geolocation({'latitude':P[i][0],'longitude':P[i][1],'accuracy':5});await g.wait_for_timeout(1500)
    await g.evaluate("document.body.classList.add('cap')");await g.wait_for_timeout(2500);await g.evaluate(idle%'__m()');await g.screenshot(path='capturas/grabando.png');print('zoom',await g.evaluate("[__m().getZoom(),__m().getBearing()]"))
    await c.close();await b.close()
asyncio.run(main())
