import asyncio,time
from playwright.async_api import async_playwright
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(channel='chrome',args=['--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    c=await b.new_context(viewport={'width':390,'height':844},has_touch=True,is_mobile=True,device_scale_factor=2,user_agent='Mozilla/5.0 (Linux; Android 14) Chrome/140 Mobile Senderalia/1.0 (+https://github.com/juanfm90/senderalia)');g=await c.new_page();W=g.wait_for_timeout;st={}
    g.on('pageerror',lambda e:print('ERR',str(e)[:300]))
    def resp(r):
        h=r.url.split('/')[2];k=(h,r.status);st[k]=st.get(k,0)+1
        if r.status>=400 and st[k]<4:print(r.status,r.url)
    g.on('response',resp);g.on('requestfailed',lambda r:print('FALLA',r.url[:120],r.failure) if 'ABORT' not in str(r.failure) else None)
    S=lambda i:g.screenshot(path=f'capturas/r{i}.png',timeout=120000)
    await g.goto('http://localhost:8000/');n=0
    for sim in('hueva','penalara'):
        await g.click(f'[data-sim={sim}]');await g.wait_for_selector('#mode:not([hidden])',timeout=180000);await W(25000);await S(n);n+=1
        await g.click('#again')
        for fr in(.35,.8):
            await W(2500);await g.click('#play') if await g.inner_text('#play')=='Pausar' else None
            q=await g.locator('#prof').bounding_box();await g.mouse.click(q['x']+q['width']*fr,q['y']+50);await W(25000);await S(n);n+=1;await g.click('#play')
        await W(2000);await g.click('#skin');await g.click('#play') if await g.inner_text('#play')=='Pausar' else None;await W(20000);await S(n);n+=1
        await g.click('#close');await W(500)
    print(st);await b.close()
asyncio.run(main())
