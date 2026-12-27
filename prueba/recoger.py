import urllib.request,urllib.parse,json,os,time
UA={'User-Agent':'Senderalia/1.0 (+https://github.com/juanfm90/senderalia)'}
get=lambda u,d=None:urllib.request.urlopen(urllib.request.Request(u,data=d,headers=UA),timeout=300).read()
os.makedirs('lib/mapa',exist_ok=True)
for n,k in(('Regular','regular'),('Bold','bold'),('Italic','italic')):
    for r in('0-255','256-511','8192-8447'):
        b=get(f'https://tiles.openfreemap.org/fonts/Noto%20Sans%20{n}/{r}.pbf');open(f'lib/mapa/{k}-{r}.pbf','wb').write(b);print('fuente',k,r,len(b))
q='''[out:json][timeout:240];(nwr[tourism=wilderness_hut](27.4,-18.4,44.2,4.6);nwr[name~"Refugio Zabala"](40.8,-4.0,40.9,-3.9););out center tags;'''
for h in('https://overpass-api.de/api/interpreter','https://overpass.kumi.systems/api/interpreter'):
    try:j=json.loads(get(h,urllib.parse.urlencode({'data':q}).encode()));break
    except Exception as e:print(h,e);time.sleep(5)
print('elementos',len(j['elements']),j.get('osm3s'))
print([e['tags'] for e in j['elements'] if 'Zabala' in e['tags'].get('name','')])
o=[]
for e in j['elements']:
    if e['tags'].get('tourism')!='wilderness_hut':continue
    c=e.get('center') or e;o.append([round(c['lon'],5),round(c['lat'],5),e['tags'].get('name','')])
o.sort();json.dump(o,open('lib/mapa/refugios.json','w'),ensure_ascii=False,separators=(',',':'));print('refugios',len(o),os.path.getsize('lib/mapa/refugios.json'))
t=json.loads(get('https://tiles.openfreemap.org/planet'));print(t['tiles'],t.get('maxzoom'),t.get('attribution'))
import math
def xy(la,lo,z):n=2**z;return int((lo+180)/360*n),int((1-math.asinh(math.tan(math.radians(la)))/math.pi)/2*n)
for nm,la,lo in(('Peñalara',40.85,-3.95),('Guadalajara',40.633,-3.166),('Madrid',40.42,-3.70)):
    for z in(8,11,13,14):
        x,y=xy(la,lo,z);v=len(get(t['tiles'][0].format(z=z,x=x,y=y)));d=len(get(f'https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png')) if z<14 else 0;print('peso',nm,z,'mapa',v,'altitud',d)
