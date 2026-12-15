#!/usr/bin/env bash
set -eu
cd build
mkdir -p game/mods game/assets/{indexes,objects}
cp legacy-crosshair-engine-1.0.0+26.3.jar loader/fabric-api-*.jar game/mods
mkdir -p test-classes
javac -proc:none -cp 'lib/*:modules/*:loader/*' -d test-classes ../tests26/LaunchCheck.java
echo '{"schemaVersion":1,"id":"legacy_launch_check","version":"1.0.0","environment":"client","entrypoints":{"client":["testmaster7.qa.LaunchCheck"]}}' > test-classes/fabric.mod.json
jar cf game/mods/launch-check.jar -C test-classes .
cd game
echo -e 'onboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:3' > options.txt
curl -fsSL --retry 3 https://piston-meta.mojang.com/v1/packages/0e12c746b66ffa00caa857e5fefe7687857f1fde/34.json -o assets/indexes/34.json
python3 - <<'PY'
import json, pathlib, subprocess
index = pathlib.Path('assets/indexes/34.json')
objects = {k:v for k,v in json.loads(index.read_text())['objects'].items()
           if '/sounds/' not in k and '/lang/' not in k and not k.endswith('sounds.json')}
index.write_text(json.dumps({'objects':objects}))
def download(data):
    h=data['hash']
    obj=h[:2]+'/'+h
    subprocess.run(['curl','-fsSL','--retry','3','--create-dirs','https://resources.download.minecraft.net/'+obj,'-o','assets/objects/'+obj],check=True)
import concurrent.futures
with concurrent.futures.ThreadPoolExecutor(6) as pool:
    list(pool.map(download,objects.values()))
PY
SDL_VIDEO_DRIVER=x11 ALSOFT_DRIVERS=null java -Xmx2G -cp '../lib/*:../loader/*' net.fabricmc.loader.impl.launch.knot.KnotClient --gameDir . --assetsDir assets --assetIndex 34 --version 26.3 --accessToken dummy --username Tester --width 1200 --height 720 >client.log 2>&1 &
pid=$!
trap 'tail -100 client.log; kill "$pid" || true' EXIT
for i in {1..125}; do
    kill -0 "$pid"
    if grep -q LEGACY_CHECK_OK client.log; then break; fi
    sleep 1
done
grep LEGACY_CHECK_OK client.log
sleep 2
import -window root panel.png
test "$(stat -c %s panel.png)" -gt 10000
kill -0 "$pid"
