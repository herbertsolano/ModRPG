#!/bin/bash
# Prueba de arranque del cliente, sin capturas: abre el juego en una pantalla virtual, entra en un mundo plano, abre todas las
# pantallas, dibuja criaturas, bloques, objetos y armaduras y visita las dimensiones (ClientSmokeTest).
# Sale con error si el juego se cierra, falta un modelo o falta una textura del mod.  Uso: tools/smoke.sh   (necesita xvfb-run)
cd "$(dirname "$0")/.." || exit 1
RUN=build/run/smoke
rm -rf $RUN/saves $RUN/crash-reports $RUN/logs $RUN/smoke-*.txt
mkdir -p $RUN/saves/smoke
cp tools/shots/level.dat $RUN/saves/smoke/
mkdir -p $RUN/saves/smoke/datapacks && cp -r tools/shots/datapack $RUN/saves/smoke/datapacks/shots
printf 'onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\nrenderDistance:4\nsimulationDistance:5\nmaxFps:260\nsoundCategory_master:0.0\nskipMultiplayerWarning:true\nmenuBackgroundBlurriness:0\n' > $RUN/options.txt
LIBGL_ALWAYS_SOFTWARE=1 timeout "${SMOKE_TIMEOUT:-1500}" xvfb-run -a -s "-screen 0 854x480x24" ./gradlew runClientSmoke --max-workers=2 < /dev/null > build/smoke.log 2>&1
code=$?
if [ ! -f $RUN/smoke-result.txt ]; then
  echo "EL JUEGO SE CERRÓ (código $code) en el paso: $(cat $RUN/smoke-step.txt 2>/dev/null || echo 'antes de entrar al mundo')"
  grep -hm1 -A12 "^Description:" $RUN/crash-reports/*.txt 2>/dev/null || grep -v ALSA build/smoke.log | tail -25
  exit 1
fi
cat $RUN/smoke-result.txt
# Avisos del registro que se verían en el juego como cuadros morados o modelos rotos
bad=$(grep -hE "Failed to load texture|Missing textures in model|Unable to load model|Unable to bake|Exception loading blockstate|Using missing texture" $RUN/logs/latest.log | grep mimod | sort -u)
[ -n "$bad" ] && echo "$bad" | cut -c1-240 | head -40
[ -z "$bad" ] && head -1 $RUN/smoke-result.txt | grep -q "^OK"
