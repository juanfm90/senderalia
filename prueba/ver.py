import asyncio,json
from playwright.async_api import async_playwright
V={'penalara':[((40.8420,-3.9560),13.2,0),((40.8325,-3.9600),14.7,0)],'hueva':[((40.655,-3.137),12.2,0),((40.6365,-3.1625),14.7,0)]}
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(channel='chrome',args=['--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    c=await b.new_context(viewport={'width':390,'height':600},device_scale_factor=2,user_agent='Mozilla/5.0 (Linux; Android 14) Chrome/140 Mobile Senderalia/1.0 (+https://github.com/juanfm90/senderalia)')
    async def shot(name,q,js=None):
        g=await c.new_page();g.on('pageerror',lambda e:print(name,'ERR',str(e)[:300]));seen=set()
        g.on('console',lambda m:(m.text not in seen and len(seen)<8 and (seen.add(m.text),print(name,m.text[:260]))))
        await g.goto('http://localhost:8000/prueba/?'+q)
        try:await g.wait_for_function('window.LISTO',timeout=90000)
        except Exception:print(name,'sin acabar')
        await g.wait_for_timeout(2500);await g.screenshot(path=f'capturas/{name}.png',timeout=120000)
        if js:print(name,await g.evaluate(js))
        await g.close()
    for r,l in V.items():
        for i,(a,z,_) in enumerate(l):
            for k in('osm','topo','nuevo'):await shot(f'{r}{i}-{k}',f'k={k}&r={r}&z={z}&c={a[0]},{a[1]}',"JSON.stringify([...new Set(M.querySourceFeatures('ofm',{sourceLayer:'poi'}).filter(f=>/hut|shelter|spring|water|viewpoint|picnic/.test(f.properties.subclass)).map(f=>f.properties.subclass+': '+(f.properties.name||'-')))])" if k=='nuevo' else None)
        a=l[1][0];await shot(f'{r}-giro',f'k=nuevo&r={r}&z={l[1][1]}&c={a[0]},{a[1]}&b=130')
        for k in('nuevo','foto'):await shot(f'{r}-3d-{k}',f'k={k}&r={r}&z=14.2&c={a[0]},{a[1]}&b={-15 if r=="penalara" else 45}&p=72')
    await b.close()
asyncio.run(main())
