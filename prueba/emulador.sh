P=io.github.juanfm90.senderalia; mkdir -p capturas; N=0
foto(){ adb exec-out screencap -p > capturas/$1.png; }
# paseo hacia el nordeste, 1 punto por segundo a unos 3 m/s
anda(){ for i in $(seq $1); do N=$((N+1)); adb emu geo fix $(python3 -c "n=$N;print(-3.166+n*2.5e-5, 40.6329+n*1.9e-5, 700+n*0.2)") >/dev/null; sleep 1; done; }
toca(){ adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; adb shell cat /sdcard/v.xml > capturas/vista.xml
  XY=$(python3 - "$1" <<'PY'
import re,sys
for m in re.finditer(r'<node [^>]*>',open('capturas/vista.xml',encoding='utf8',errors='ignore').read()):
    t=re.search(r' text="([^"]*)"',m[0]);d=re.search(r'content-desc="([^"]*)"',m[0]);b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',m[0])
    if sys.argv[1] in ((t and t[1]),(d and d[1])):x=list(map(int,b.groups()));print((x[0]+x[2])//2,(x[1]+x[3])//2);break
PY
); echo "toca [$1] -> $XY"; [ -n "$XY" ] && adb shell input tap $XY; }
textos(){ adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; echo "  $1: $(adb shell cat /sdcard/v.xml | grep -oE ' text="[^"]+"' | sed 's/ text=//' | tr -d '"' | head -28 | tr '\n' '|')"; }
adb shell settings put global hide_error_dialogs 1; sleep 45; adb install -r senderalia.apk
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $P android.permission.$p; done
adb shell settings put secure location_mode 3; adb shell svc power stayon false
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep -E "Status|TotalTime"
sleep 5; foto 0-arranque; textos arranque
reg(){ echo "== registro $1"; adb logcat -d -b main,system,crash,events | grep -E "$P|webview|WebViewFactory|launcher3|nexuslauncher" | grep -E "am_|wm_|Killing|has died|Force|ANR|crash|FATAL|finish|WIN DEATH|Displayed|TO_BACK" | cut -c1-230 | tail -${2:-25}; }
reg arranque; anda 8; foto e0-inicio; textos inicio
if ! grep -q 'text="Grabar"' <(adb shell cat /sdcard/v.xml); then adb shell am start -W -n $P/.MainActivity | grep -E 'Status|LaunchState'; sleep 6; textos reintento; fi
echo "webview $(adb shell dumpsys package com.google.android.webview | grep -m1 versionName)"
toca "Guardar mapa"; sleep 3; foto e1-pregunta; toca "Sí, guardar"; for i in $(seq 40); do sleep 3; textos descarga > /tmp/d; grep -q "Mapa guardado" /tmp/d && break; done; cat /tmp/d; foto e2-guardado
toca Grabar; anda 12; foto e3-grabando; textos grabando
adb shell input keyevent KEYCODE_SLEEP; sleep 1; echo "bloqueado: $(adb shell dumpsys activity services $P | grep -c 'isForeground=true')"; anda 25; adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard; sleep 5; foto e4-tras-bloqueo; textos "tras 45 s bloqueado"
echo "== sin red"; adb shell cmd connectivity airplane-mode enable; adb shell svc wifi disable; adb shell svc data disable; sleep 3; adb shell ping -c1 -W2 8.8.8.8 2>&1 | tail -1
anda 12; foto e5-sin-red; adb shell am force-stop $P; sleep 2; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 10; foto e6-reabierta; textos "reabierta sin red"
adb shell input tap 540 2218; sleep 3; foto e7-pausa; adb shell input tap 803 2218; sleep 30; foto e8-3d-sin-red; adb shell input tap 158 2229; sleep 10; foto e9-repite; adb shell input tap 158 330; sleep 1; adb shell input tap 420 219; sleep 6; foto e91-otra
echo "servicio al terminar: $(adb shell dumpsys activity services $P | grep -c 'isForeground=true')"
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)" | cut -c1-300 | sort | uniq -c | tail -25
