P=io.github.juanfm90.senderalia; mkdir -p capturas; N=0
foto(){ adb exec-out screencap -p > capturas/$1.png; }
# paseo hacia el nordeste, 1 punto por segundo a unos 3 m/s
anda(){ for i in $(seq $1); do N=$((N+1)); adb emu geo fix $(python3 -c "n=$N;print(-3.166+n*8e-5, 40.6329+n*6e-5, 700+n*0.2)") >/dev/null; sleep 1; done; }
vista(){ for k in 1 2 3 4; do adb shell rm -f /sdcard/v.xml; adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; adb shell cat /sdcard/v.xml 2>/dev/null > capturas/vista.xml; [ $(wc -c < capturas/vista.xml) -gt 300 ] && return; done; echo "  (sin vista)"; }
busca(){ vista
  XY=$(python3 - "$1" <<'PY'
import re,sys
for m in re.finditer(r'<node [^>]*>',open('capturas/vista.xml',encoding='utf8',errors='ignore').read()):
    t=re.search(r' text="([^"]*)"',m[0]);d=re.search(r'content-desc="([^"]*)"',m[0]);b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',m[0])
    if b and any(x and x.startswith(sys.argv[1]) for x in ((t and t[1]),(d and d[1]))):
        x=list(map(int,b.groups()))
        if x[2]-x[0]<20 or x[3]-x[1]<20:continue
        print((x[0]+x[2])//2,(x[1]+x[3])//2);break
PY
); }
toca(){ XY=; for q in 1 2 3; do busca "$1"; [ -n "$XY" ] && break; sleep 1; done; echo "toca [$1] -> $XY"; [ -n "$XY" ] && adb shell input tap $XY; }
textos(){ vista; echo "  $1: $(grep -oE ' text="[^"]+"' capturas/vista.xml | sed 's/ text=//' | tr -d '"' | grep -v 'OpenS\|OpenF\|OpenM\|Map marker' | head -34 | tr '\n' '|')"; }
adb shell settings put global hide_error_dialogs 1; sleep 180; adb install -r senderalia.apk
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $P android.permission.$p; done
adb shell settings put secure location_mode 3; adb shell svc power stayon false; adb shell settings put system screen_off_timeout 600000
adb shell cmd package query-services -a android.intent.action.TTS_SERVICE | grep -i packageName | head -3
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 12; textos inicio
for q in 1 2 3 4; do adb shell input swipe 540 1700 540 600 300; sleep 1; toca "Cotos"; [ -n "$XY" ] && break; adb shell am start -n $P/.MainActivity; sleep 8; done
sleep 55; foto d1-resumen; adb shell input swipe 540 1900 540 900 1500; sleep 2; foto d2-abajo
for y in 1190 1240 1140; do adb shell input tap 887 $y; sleep 2; done; foto d3-grafica; adb shell input tap 420 220; sleep 4; foto d4-girada; adb shell input tap 900 500; sleep 1; foto d45-punto; adb shell input keyevent 4; sleep 4; foto d5-vuelta
for k in 1 2 3 4; do adb shell input swipe 540 1900 540 300 200; sleep 1; done; adb shell input tap 260 2070; sleep 20; foto d7-video
for k in $(seq 110); do sleep 10; [ "$(adb shell ls /sdcard/Movies/Senderalia 2>/dev/null | grep -c 'mp4$')" -gt 0 ] && break; done; sleep 4; echo "tras $((k*10)) s"; foto d8-fin; textos fin
adb shell ls -la /sdcard/Movies/Senderalia; adb shell content query --uri content://media/external/video/media --projection _display_name:duration:width:height:is_pending | head
F=$(adb shell ls /sdcard/Movies/Senderalia | head -1 | tr -d '\r'); adb pull "/sdcard/Movies/Senderalia/$F" capturas/ruta.mp4
adb shell dumpsys package com.google.android.webview | grep -m1 versionName
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CODEC|VIDEO|CONSOLE)" | cut -c1-400 | sort | uniq -c | tail -25
