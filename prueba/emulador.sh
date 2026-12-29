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
python3 prueba/garmin_falso.py > prueba/servidor.txt 2>&1 &
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 12; anda 5
for q in 1 2 3 4; do toca Grabar; [ -n "$XY" ] && break; adb shell am start -n $P/.MainActivity; sleep 8; done; rm -f /tmp/pos; sleep 1; anda 75; foto g0-graba
toca Pausar; sleep 1; toca Terminar; sleep 0.3; toca Terminar; sleep 12; foto g1-movil; textos movil; adb shell input swipe 540 1900 540 1200 1200; sleep 1; foto g1b
toca Cerrar; sleep 2; toca Perfil; sleep 2; for k in 1 2 3 4 5 6; do busca "Garmin Connect"; [ -n "$XY" ] && break; adb shell input swipe 540 1700 540 900 600; sleep 1; done; adb shell input swipe 540 1500 540 1000 800; sleep 1; foto g2-perfil
toca Conectar ultimo; sleep 2; foto g3-form; toca "Clave" ; sleep 1; adb shell input text mala; adb shell input keyevent 4; sleep 1; toca Conectar ultimo; sleep 4; foto g4-mala; textos mala
toca "Clave"; sleep 1; adb shell input keyevent KEYCODE_MOVE_END; for k in 1 2 3 4; do adb shell input keyevent 67; done; adb shell input text buena-1; adb shell input keyevent 4; sleep 1; toca Conectar ultimo; sleep 8; foto g5-buena; textos buena
adb shell am force-stop $P; sleep 2; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 14; toca Progreso; sleep 2; foto g6-progreso; textos progreso; adb shell input swipe 540 1900 540 900 900; sleep 1; toca Senderismo ultimo; sleep 12; adb shell input swipe 540 1900 540 1200 1200; sleep 2; foto g7-reloj; textos reloj
toca "Usar la del móvil"; sleep 8; foto g8-vuelta; textos vuelta
cat prueba/servidor.txt
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)" | cut -c1-400 | sort | uniq -c | tail -25
