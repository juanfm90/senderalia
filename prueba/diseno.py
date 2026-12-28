import os, asyncio, http.server, threading, functools, json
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
s=s[:i]+"window.__r=()=>R3;window.__m=()=>map;window.__A=()=>A;window.__f=v=>{f=v;show()};window.__play=v=>{playing=v};window.__tour=v=>{tour=v};window.__T=(g,d)=>{T.segs=g;T.dist=d;drawTrack()};\n"+s[i:]
s=s.replace('</style>\n</head>','body.cap :is(#panel,.over,#note,#cred,#mcred,.tag,.maplibregl-marker){display:none!important}\n</style>\n</head>',1)
open('cap.html','w').write(s)
class H(http.server.SimpleHTTPRequestHandler):
    def log_message(self,*a):pass
threading.Thread(target=http.server.ThreadingHTTPServer(('',8765),H).serve_forever,daemon=True).start()
U='http://localhost:8765/cap.html'
O='/tmp/marcos/';os.makedirs(O,exist_ok=True)
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    async def page(w,h,d=2):
        c=await b.new_context(viewport={'width':w,'height':h},device_scale_factor=d,has_touch=True,is_mobile=True,locale='es-ES')
        g=await c.new_page();g.set_default_timeout(240000);g.on('pageerror',lambda e:print('ERR',str(e)[:300]));await g.goto(U);await g.wait_for_timeout(2500);return c,g
    idle="new Promise(r=>{const m=%s;let n=0,k=0;const t=setInterval(()=>{if(m.areTilesLoaded()&&++n>=%d||++k>%d){clearInterval(t);r()}},120)})"
    cap="document.body.classList.add('cap')"
    async def see(g):await g.click('[data-sim=hueva]');await g.wait_for_selector('#mode:not([hidden])',timeout=240000);await g.wait_for_timeout(2500)
    async def hero():
        c,g=await page(390,600);await see(g);await g.evaluate(cap);await g.evaluate("window.__stop=1");await g.wait_for_timeout(1000)
        J="()=>{const a=__A(),P=a.P[Math.round((a.P.length-1)*.9)],m=__r().cam().map;m.jumpTo({center:[P.lo,P.la],zoom:14.2,pitch:66,bearing:44,padding:{top:80,bottom:0,left:0,right:0}})}"
        await g.evaluate(J);await g.wait_for_timeout(1500);await g.evaluate(idle%('__r().cam().map',8,200));await g.screenshot(path=O+'p-foto.png')
        await g.evaluate("__r().skin(false)");await g.wait_for_timeout(2500);await g.evaluate(idle%('__r().cam().map',8,250));await g.screenshot(path=O+'p-mapa.png');await c.close()
        c,g=await page(390,640);await see(g);await g.evaluate(cap);await g.evaluate("document.getElementById('mode').click()");await g.wait_for_timeout(3500);await g.evaluate(idle%('__m()',8,250))
        await g.screenshot(path=O+'p-2d.png');print('PX2D',await g.evaluate("JSON.stringify(Array.from({length:121},(_,i)=>{const a=__A(),q=a.P[Math.round((a.P.length-1)*i/120)],m=__m().project([q.lo,q.la]);return [Math.round(m.x*10)/10,Math.round(m.y*10)/10]}))"));await c.close()
    async def rep(k):
        c,g=await page(390,640,1.25);await see(g);await g.evaluate("document.getElementById('again').click()");await g.wait_for_timeout(600);await g.evaluate("__play(false)");await g.evaluate(cap);await g.evaluate(f"__f({k*30}/120)");await g.wait_for_timeout(6000)
        for i in range(k*30,k*30+(31 if k==3 else 30)):
            await g.evaluate(f"__tour(true);__f({min(i/120,.9995)})");await g.wait_for_timeout(900);await g.evaluate(idle%('__r().cam().map',4,40));await g.screenshot(path=O+f'r{i:03d}.png')
        print('rep',k);await c.close()
    async def mapa():
        import math
        c,g=await page(2000,1600,1.25);P=await g.evaluate("JSON.parse(document.getElementById('simdata').textContent)[0].pts");await g.evaluate(cap)
        kx=math.cos(math.radians(P[0][0]));D=[0]
        for u,v in zip(P,P[1:]):D.append(D[-1]+math.hypot((u[0]-v[0])*111.32,(u[1]-v[1])*kx*111.32))
        n=[i for i,v in enumerate(D) if v<=1.1];Q=[P[i] for i in n];la=(min(q[0] for q in Q)+max(q[0] for q in Q))/2;lo=(min(q[1] for q in Q)+max(q[1] for q in Q))/2
        await g.evaluate("([lo,la])=>__m().jumpTo({center:[lo,la],zoom:16,bearing:0,pitch:0})",[lo,la]);await g.wait_for_timeout(3000);await g.evaluate(idle%('__m()',10,300));await g.screenshot(path=O+'m-mapa.png')
        print('PXM',await g.evaluate("(Q)=>JSON.stringify(Q.map(q=>{const m=__m().project([q[1],q[0]]);return [Math.round(m.x*10)/10,Math.round(m.y*10)/10]}))",Q));print('KMM',json.dumps([round(D[i],4) for i in n]));print('ALT',json.dumps([P[i][2] for i in n]))
        await g.evaluate("document.getElementById('layer').click()");await g.wait_for_timeout(3500);await g.evaluate(idle%('__m()',10,300));await g.screenshot(path=O+'m-relieve.png');print('capa',await g.evaluate("document.getElementById('layer').textContent"));await c.close()
    async def safe(f):
        try:await f
        except Exception as e:print('FALLO',str(e)[:400])
    await asyncio.gather(safe(hero()),safe(mapa()));await asyncio.gather(*[safe(rep(k)) for k in range(4)]);await b.close()
asyncio.run(main())
from PIL import Image
import glob
D='capturas/'
for f in('p-foto','p-mapa','p-2d','m-mapa','m-relieve'):
    if os.path.exists(O+f+'.png'):Image.open(O+f+'.png').convert('RGB').save(D+f+'.webp',quality=78,method=6)
F=sorted(glob.glob(O+'r???.png'));print('marcos',len(F))
if F:
    w,h=Image.open(F[0]).size
    for k in range(0,121,20):
        o=Image.new('RGB',(w*5,h*4))
        for j in range(20):
            f=O+f'r{k+j:03d}.png'
            if os.path.exists(f):o.paste(Image.open(f).convert('RGB'),(w*(j%5),h*(j//5)))
        o.save(D+f's{k//20}.webp',quality=62,method=6)
