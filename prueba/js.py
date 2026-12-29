import sys,json,subprocess,urllib.request,time
import websocket
def run(js):
    for k in range(12):
        try:
            s=subprocess.run("adb shell cat /proc/net/unix | grep -o 'webview_devtools_remote_[0-9]*' | sort -u | tail -1",shell=True,capture_output=True,text=True).stdout.strip()
            subprocess.run(['adb','forward','tcp:9222','localabstract:'+s],capture_output=True)
            t=[x for x in json.load(urllib.request.urlopen('http://127.0.0.1:9222/json',timeout=5)) if 'index.html' in x['url']][0]
            w=websocket.create_connection(t['webSocketDebuggerUrl'].replace('localhost','127.0.0.1'),suppress_origin=True,timeout=60)
            w.send(json.dumps({'id':1,'method':'Runtime.evaluate','params':{'expression':'(async()=>{'+js+'})()','awaitPromise':True,'returnByValue':True}}))
            while True:
                r=json.loads(w.recv())
                if r.get('id')==1:return r['result'].get('result',{}).get('value',r['result'])
        except Exception as e:err=e;time.sleep(3)
    return 'sin web: '+repr(err)
print(run(sys.argv[1]))
