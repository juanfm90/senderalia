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
adb shell pm grant $P android.permission.health.WRITE_HEART_RATE && echo "escritura concedida"
adb shell pm list packages | grep -i health
adb logcat -c; adb shell am start -W -n $P/.MainActivity | grep Status; sleep 8; anda 6; textos inicio; toca Grabar; anda 40
adb shell input tap 540 2218; sleep 3; adb shell input tap 803 2218; sleep 30; foto h0-resumen
adb shell am start -n $P/.Semilla; sleep 5; adb logcat -d -s SEMILLA | tail -3
adb shell am start -n $P/.MainActivity; sleep 5; foto h1-boton; textos resumen; toca "Añadir"; sleep 6; foto h2-permiso; textos permiso
adb shell uiautomator dump /sdcard/v.xml; adb shell cat /sdcard/v.xml | tr '>' '\n' | grep -oE 'text="[^"]+".*(checkable="true"|clickable="true").*bounds="[^"]+"' | sed -E 's/ index.*clickable/ clickable/' | cut -c1-200
for x in "Allow all" "Permitir todo"; do toca "$x"; done; sleep 2; foto h3-permiso; toca Allow; sleep 7; foto h4-pulso; textos "con pulso"
adb shell am start -a android.intent.action.VIEW_PERMISSION_USAGE -c android.intent.category.HEALTH_PERMISSIONS -n $P/.ViewPermissionUsageActivity; sleep 3; foto h5-privacidad
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: (java|kotlin|android|Caused|	at io.github)|chromium: .*(Uncaught|CONSOLE)|HealthConnect.*(rror|xception)" | cut -c1-300 | sort | uniq -c | tail -15
