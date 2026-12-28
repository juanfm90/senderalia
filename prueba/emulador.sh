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
    if any(x and x.startswith(sys.argv[1]) for x in ((t and t[1]),(d and d[1]))):x=list(map(int,b.groups()));print((x[0]+x[2])//2,(x[1]+x[3])//2);break
PY
); }
toca(){ XY=; for q in 1 2 3; do busca "$1"; [ -n "$XY" ] && break; sleep 1; done; echo "toca [$1] -> $XY"; [ -n "$XY" ] && adb shell input tap $XY; }
textos(){ vista; echo "  $1: $(grep -oE ' text="[^"]+"' capturas/vista.xml | sed 's/ text=//' | tr -d '"' | grep -v 'OpenS\|OpenF\|OpenM\|Map marker' | head -34 | tr '\n' '|')"; }
adb shell settings put global hide_error_dialogs 1; sleep 200; adb install -r senderalia.apk
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION POST_NOTIFICATIONS; do adb shell pm grant $P android.permission.$p; done
adb shell settings put secure location_mode 3; adb shell svc power stayon false; adb shell settings put system screen_off_timeout 600000
adb shell cmd package query-services -a android.intent.action.TTS_SERVICE | grep -i packageName | head -3
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 12; anda 6
textos inicio; for q in 1 2 3 4; do toca Grabar; [ -n "$XY" ] && break; adb shell dumpsys activity activities | grep -m1 ResumedActivity; adb logcat -d | grep -E "$P" | grep -iE 'died|kill|crash|ANR|finish' | cut -c1-220 | tail -5; adb shell am start -n $P/.MainActivity; sleep 8; done; sleep 1; anda 20; foto c0-grabando; adb shell locksettings set-pin 1234
adb shell input keyevent 26; sleep 2; anda 105 & for i in $(seq 56); do sleep 2; adb shell dumpsys audio 2>/dev/null | grep -iE "senderalia|USAGE_ASSISTANCE_NAVIGATION" | tail -2; done | sort | uniq -c | tail -14; wait; N=$((N+105))
adb logcat -d | grep -E "TextToSpeech|GoogleTTS|SynthesisS|TTS\." | cut -c1-200 | tail -12
adb shell dumpsys audio | grep -E 'senderalia' | tail -6; adb shell input keyevent 224; sleep 2; foto c1-bloqueada; adb shell input tap 965 690; sleep 2; foto c15-abierta; for y in 880 920 960; do adb shell input tap 237 $y; sleep 1; done; sleep 2; foto c2-pausada; adb shell dumpsys notification --noredact | grep -E "android.(title|text)=" | head -3; echo "servicio: $(adb shell dumpsys activity services $P | grep -c 'ServiceRecord')"
anda 6; adb shell input keyevent 224; adb shell input keyevent 82; sleep 2; adb shell input text 1234; adb shell input keyevent 66; sleep 3; foto c25-desbloqueo; adb shell am start -n $P/.MainActivity; sleep 4; foto c3-abierta; textos abierta
toca Seguir; anda 12; textos sigue; toca Pausar; sleep 1; foto c4-pausa; toca Terminar; adb shell input swipe 800 2100 800 2100 1500; sleep 12; foto c5-resumen; textos resumen
toca Cerrar; sleep 2; toca Progreso; sleep 2; foto c6-progreso; toca Perfil; sleep 2; foto c7-perfil; textos perfil
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)" | cut -c1-300 | sort | uniq -c | tail -15
