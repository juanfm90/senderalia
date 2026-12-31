P=io.github.juanfm90.senderalia; mkdir -p capturas; N=0
foto(){ adb exec-out screencap -p > capturas/$1.png; }
# paseo hacia el nordeste, 1 punto por segundo a unos 3 m/s
anda(){ for i in $(seq $1); do N=$((N+1)); C=$(python3 -c "n=$N;print(-3.166+n*8e-5, 40.6329+n*6e-5, 700+n*0.2)"); adb emu geo fix $C >/dev/null; echo "$(date +%s.%N) $C" >> /tmp/pos; sleep 1; done; }
vista(){ for k in 1 2 3 4; do adb shell rm -f /sdcard/v.xml; adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; adb shell cat /sdcard/v.xml 2>/dev/null > capturas/vista.xml; [ $(wc -c < capturas/vista.xml) -gt 300 ] && return; done; echo "  (sin vista)"; }
busca(){ vista
  XY=$(python3 - "$@" <<'PY'
import re,sys
for m in re.finditer(r'<node [^>]*>',open('capturas/vista.xml',encoding='utf8',errors='ignore').read()):
    t=re.search(r' text="([^"]*)"',m[0]);d=re.search(r'content-desc="([^"]*)"',m[0]);b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',m[0])
    if b and any(x and x.startswith(sys.argv[1]) for x in ((t and t[1]),(d and d[1]))):
        x=list(map(int,b.groups()))
        if x[2]-x[0]<20 or x[3]-x[1]<20:continue
        r=((x[0]+x[2])//2,(x[1]+x[3])//2)
        if len(sys.argv)<3:break
if 'r' in dir():print(*r)
PY
); }
toca(){ XY=; for q in 1 2 3; do busca "$@"; [ -n "$XY" ] && break; sleep 1; done; echo "toca [$1] -> $XY"; [ -n "$XY" ] && adb shell input tap $XY; }
textos(){ vista; echo "  $1: $(grep -oE ' text="[^"]+"' capturas/vista.xml | sed 's/ text=//' | tr -d '"' | grep -v 'OpenS\|OpenF\|OpenM\|Map marker' | head -34 | tr '\n' '|')"; }
adb shell settings put global hide_error_dialogs 1; sleep 180; adb install -r senderalia.apk
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $P android.permission.$p; done
adb shell settings put secure location_mode 3; adb shell svc power stayon false; adb shell settings put system screen_off_timeout 600000
adb shell cmd package query-services -a android.intent.action.TTS_SERVICE | grep -i packageName | head -3
python3 -m pip install -q --break-system-packages websocket-client 2>&1 | tail -1
python3 prueba/garmin_falso.py > prueba/servidor.txt 2>&1 &
J(){ python3 prueba/js.py "$1"; }
D='const $=i=>document.getElementById(i),z=ms=>new Promise(r=>setTimeout(r,ms)),X=i=>$(i).innerText.replace(/\n+/g," / ");'
BD='const q=indexedDB.open("senderalia",1);await new Promise(r=>q.onsuccess=r);const t=q.result.transaction(["meta","datos"]),a=t.objectStore("meta").getAll(),b=t.objectStore("datos").getAll();await new Promise(r=>t.oncomplete=r);q.result.close();return JSON.stringify([a.result.map(m=>[m.name,m.reloj,Math.round(m.dist),m.gk,m.kcal]),b.result.map(d=>[d.segs.flat().length,d.segs.flat()[20],!!d.tel,d.tel&&d.tel.part,d.tel&&d.tel.win,(d.hr||[]).length])]);'
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 12; anda 5
J "$D \$('start').click();await z(500);return document.body.dataset.s"; rm -f /tmp/pos; anda 75; foto g0
J "$D \$('pause').click();await z(400);\$('stop').click();\$('stop').click();await z(9000);return document.body.dataset.s+' '+X('tot')+' kc '+X('burn')+' tarjeta '+!\$('wat').hidden"; J "$BD"
J "$D \$('close').click();await z(500);\$('me').click();await z(500);\$('gar').scrollIntoView({block:'center'});\$('gargo').click();await z(500);return X('cclk')"; foto g1
J "$D \$('garkey').value='mala';\$('garok').click();await z(4000);return X('garm')+' | '+SenderaliaNative.garminState()"
J "$D \$('garkey').value=' buena-1 ';\$('garok').click();await z(1500);return X('garst')+' | '+SenderaliaNative.garminState()+' | '+X('note')"; sleep 8; J "$BD"; foto g2
adb shell am force-stop $P; sleep 2; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 12
J "$D \$('open').click();await z(800);document.querySelector('#items button').click();await z(9000);\$('wat').scrollIntoView({block:'end'});return SenderaliaNative.garminState()+' '+X('wat')+' | '+X('tot')+' | '+X('burn')"; foto g3
J "$D \$('watb').click();await z(5000);return X('wat')+' | '+X('tot')+' | '+X('burn')"; J "$BD"
J "$D \$('watb').click();await z(8000);return X('wat')+' | '+X('tot')+' | '+X('burn')"; J "$BD"
OLD='const q=indexedDB.open("senderalia",1);await new Promise(r=>q.onsuccess=r);const t=q.result.transaction(["meta"],"readwrite").objectStore("meta"),a=t.getAll();await new Promise(r=>a.onsuccess=r);for(const m of a.result){delete m.gk;delete m.kcal;t.put(m)}await new Promise(r=>t.transaction.oncomplete=r);q.result.close();return "como en la version 21"'
J "$OLD"; adb shell am force-stop $P; sleep 2; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 22; echo enlazada-de-antes; J "$BD"; J "$D \$('open').click();await z(800);const l=X('items');document.querySelector('#items button').click();await z(6000);\$('burn').scrollIntoView({block:'center'});return l+' || '+X('wat')+' | '+X('tot')+' | '+X('burn')"; foto g5
kill %1 2>/dev/null; pkill -f garmin_falso; J "$D \$('watb').click();await z(4000);\$('watb').click();await z(6000);return 'sin servidor: '+X('wat')+' | '+X('tot')+' | '+X('burn')"; J "$BD"; foto g4
J "$D SenderaliaNative.garminForget();return SenderaliaNative.garminState()"
cat prueba/servidor.txt
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)" | cut -c1-400 | sort | uniq -c | tail -25
