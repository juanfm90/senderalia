P=io.github.juanfm90.senderalia; mkdir -p capturas; N=0
foto(){ adb exec-out screencap -p > capturas/$1.png; }
# paseo hacia el nordeste, 1 punto por segundo a unos 3 m/s
anda(){ for i in $(seq $1); do N=$((N+1)); adb emu geo fix $(python3 -c "n=$N;print(-3.166+n*8e-5, 40.6329+n*6e-5, 700+n*0.2)") >/dev/null; sleep 1; done; }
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
adb shell settings put secure location_mode 3; adb shell svc power stayon false; adb shell settings put system screen_off_timeout 600000
adb shell cmd package query-services -a android.intent.action.TTS_SERVICE | grep -i packageName | head -3
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 10; anda 6; foto a0-inicio; textos inicio
toca Grabar; sleep 1; anda 25; foto a1-grabando; textos grabando
adb shell input keyevent 26; anda 70; adb shell input keyevent 224; sleep 2; foto a2-bloqueada; textos bloqueada
adb shell dumpsys notification --noredact | grep -E "android.title=|android.text=|android.subText=|visibility=|importance=" | head -12
adb logcat -d | grep -iE "tts|TextToSpeech|SpeechSynth" | cut -c1-200 | tail -12; adb shell dumpsys audio | grep -iE "senderalia" | tail -5
anda 5; adb shell wm dismiss-keyguard; sleep 1; adb shell input keyevent 3; sleep 1; adb shell cmd statusbar expand-notifications; sleep 2; foto a3-panel; textos panel; toca Pausar; sleep 2; foto a4-pausada; textos pausada
adb shell dumpsys activity services $P | grep -c "RecorderService"; anda 5; toca "Toca para seguir o terminar"; sleep 4; foto a5-abierta; textos abierta
adb shell cmd statusbar collapse; toca Seguir; anda 12; foto a6-sigue; textos sigue
adb shell input keyevent 3; sleep 1; adb shell am kill $P; anda 8; adb shell am start -n $P/.MainActivity; sleep 6; textos vuelta
toca Pausar; sleep 1; toca Terminar; sleep 0.3; toca Terminar; sleep 9; foto a7-resumen; textos resumen
toca Cerrar; sleep 2; toca Progreso; sleep 2; foto a8-progreso; toca Perfil; sleep 2; foto a9-perfil
adb shell input keyevent 3; sleep 1; adb shell input swipe 540 1900 540 500; sleep 3; foto b0-iconos
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)" | cut -c1-300 | sort | uniq -c | tail -15
