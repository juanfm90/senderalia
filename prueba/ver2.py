import asyncio,re,json,sys
from playwright.async_api import async_playwright
sys.path.insert(0,'prueba');MOCK=open('prueba/nativo.js').read()
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(channel='chrome',args=['--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    c=await b.new_context(viewport={'width':390,'height':844},has_touch=True,is_mobile=True,device_scale_factor=2,permissions=['geolocation'],geolocation={'latitude':40.8405,'longitude':-3.9545,'accuracy':9},user_agent='Mozilla/5.0 (Linux; Android 14) Chrome/140 Mobile Senderalia/1.0 (+https://github.com/juanfm90/senderalia)')
    await c.add_init_script("if(location.port==='8000'){"+MOCK+"}")
    g=await c.new_page();W=g.wait_for_timeout;n=[0];off=[False]
    async def cut(r):
        if off[0] and 'localhost' not in r.request.url:await r.abort()
        else:await r.continue_()
    await c.route('**/*',cut)
    g.on('pageerror',lambda e:print('ERR',str(e)[:300]))
    def resp(r):
        if r.status>=400:print('fallo',r.status,r.url[:140])
    g.on('response',resp)
    async def S(t):
        await g.screenshot(path=f'capturas/a{n[0]}.png',timeout=120000);print('peso captura',n[0],t);n[0]+=1
    await g.goto('http://localhost:8000/');await W(15000);await S('inicio')
    await g.click('#offl');await W(400);print('peso nota',await g.inner_text('#note'));await g.click('#offl')
    for _ in range(300):
        await W(500)
        if 'Guardar mapa' in await g.inner_text('#offl'):break
    print('peso nota',await g.inner_text('#note'));await S('guardada')
    await g.click('[data-sim=penalara]');await W(9000);await S('grabando');await g.wait_for_selector('#mode:not([hidden])',timeout=180000);await W(12000);await S('3D foto')
    await g.click('#offl');await W(300);print('peso nota',await g.inner_text('#note'));await g.click('#offl')
    for _ in range(300):
        await W(500)
        if 'Mapa guardado' in await g.inner_text('#offl'):break
    print('peso nota',await g.inner_text('#note'));await g.click('#mode');await W(8000);await S('2D')
    off[0]=True;await g.reload();await W(9000);await S('sin red inicio')
    await g.click('#open');await W(500);print('peso lista',(await g.inner_text('#mapl')).replace('\n','/'));await S('lista');await g.locator('#items button').first.click();await g.wait_for_selector('#mode:not([hidden])',timeout=90000);await W(20000);await S('3D sin red')
    await g.click('#again');await W(9000);await g.click('#play');await W(12000);await S('repite 3D sin red');await g.click('#mode');await W(8000);await S('repite 2D sin red')
    await b.close()
asyncio.run(main())
