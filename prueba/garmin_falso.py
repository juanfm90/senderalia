# Garmin de mentira para la prueba: misma forma de responder que la API personal
import http.server,json,time,io,zipfile,sys
sys.path.insert(0,'prueba')
from mkfit import fit
def pos():
    P=[tuple(map(float,l.split())) for l in open('/tmp/pos')];return P
class H(http.server.BaseHTTPRequestHandler):
    def r(s,c,b=b'',t='application/json'):
        s.send_response(c);s.send_header('Content-Type',t);s.send_header('Content-Length',str(len(b)));s.end_headers();s.wfile.write(b);print(s.command,s.path,s.headers.get('Authorization'),s.headers.get('Accept'),s.headers.get('User-Agent'),'->',c,len(b),flush=True)
    def log_message(s,*a):pass
    def do_POST(s):
        ok=s.path=='/personalapitoken-service/personal-api/personal-api-key/token' and s.headers.get('Authorization')=='ApiKey buena-1'
        s.r(200,b'eyJ.falso',t='text/plain') if ok else s.r(401)
    def do_GET(s):
        if s.headers.get('Authorization')!='Bearer eyJ.falso':return s.r(401)
        P=pos();t0,t1=P[0][0]+8,P[-1][0]-12
        g=lambda t:time.strftime('%Y-%m-%d %H:%M:%S',time.gmtime(t))
        if s.path.startswith('/activitylist-service'):
            return s.r(200,json.dumps([{'activityId':111,'startTimeGMT':g(t0-9000),'duration':3000.5},{'activityId':987654321012,'activityName':'Guadalajara Caminar','calories':1012.0,'bmrCalories':167.0,'startTimeGMT':g(t0),'duration':t1-t0,'elapsedDuration':t1-t0}]).encode())
        if s.path=='/download-service/files/activity/987654321012':
            W=[[la+.00006,lo,al,t*1000,100+i%40] for i,(t,lo,la,al) in enumerate(P) if t0<=t<=t1];z=io.BytesIO()
            with zipfile.ZipFile(z,'w',zipfile.ZIP_DEFLATED) as f:f.writestr('987654321012_ACTIVITY.fit',fit(W))
            return s.r(200,z.getvalue(),t='application/x-zip-compressed')
        s.r(404)
http.server.ThreadingHTTPServer(('0.0.0.0',9000),H).serve_forever()
