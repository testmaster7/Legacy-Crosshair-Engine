"""Build a single Fabric target with JDK 25, curl and Python 3.10+."""
from pathlib import Path
import os, sys, json, hashlib, shutil, subprocess, zipfile, io, concurrent.futures
root = Path(__file__).resolve().parent
os.chdir(root)
game = sys.argv[1]
target = json.loads(Path("targets.json").read_text())[game]
legacy = game.startswith("1.")
work = root / "build" / game
work.mkdir(exist_ok=True, parents=True)
os.chdir(work)

def run(*args):
    subprocess.run(args, check=True)

def fetch(pair):
    file, (url, digest) = pair
    path = Path(file)
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists():
        run("curl", "-fsSL", "--retry", "3", "-o", path, url)
    algorithm = hashlib.sha1 if len(digest)==40 else hashlib.sha256
    if algorithm(path.read_bytes()).hexdigest()!=digest:
        path.unlink()
        raise ValueError(file)

pins = json.loads((root/"dependencies.json").read_text())
with concurrent.futures.ThreadPoolExecutor(6) as pool:
    list(pool.map(fetch, list(pins["common"].items())+list(pins[game].items())))
    info = json.loads(Path("game.json").read_text())
    libs = { "lib/"+Path(a["path"]).name:(a["url"],a["sha1"])
             for lib in info["libraries"] if "natives-" not in lib["name"] and "org.ow2.asm:" not in lib["name"]
             for a in [lib["downloads"]["artifact"]] }
    list(pool.map(fetch,libs.items()))

with zipfile.ZipFile(next(Path("lib").glob("fabric-loader-*.jar"))) as loader:
    Path("lib/extra.jar").write_bytes(loader.read(next(n for n in loader.namelist() if "mixinextras" in n and n.endswith(".jar"))))
with zipfile.ZipFile("api.jar") as bundle, zipfile.ZipFile("flat.jar","w") as output:
    for name in bundle.namelist():
        if name.endswith(".jar"):
            with zipfile.ZipFile(io.BytesIO(bundle.read(name))) as module:
                for f in module.namelist():
                    if f.endswith(".class") and f not in output.NameToInfo:
                        output.writestr(f,module.read(f))

def remap(src,dst,source,dest,*options):
    Path(dst).unlink(missing_ok=True)
    run("java","-jar","tr.jar",src,dst,"maps.tiny",source,dest,*options)

if legacy:
    with zipfile.ZipFile("im.jar") as z:
        Path("inter").write_bytes(z.read("mappings/mappings.tiny"))
    run("java","-cp","mapping.jar",root/"MapGen.java")
    remap("client.jar","named.jar","official","named","--ignoreConflicts")
    remap("flat.jar","fapi.jar","intermediary","named","--ignoreConflicts")
else:
    shutil.copy("client.jar","named.jar")
    shutil.copy("flat.jar","fapi.jar")
extra = []
# OPTIONAL
cp = os.pathsep.join([*extra,"named.jar","fapi.jar","lib/*"])
shutil.rmtree("classes",ignore_errors=True)
run("javac","--release","21" if legacy else "25","-encoding","UTF-8","-proc:none","-cp",cp,"-d","classes",*sorted((root/target["source"]).rglob("*.java")))
run("jar","cf","compiled.jar","-C","classes",".")
if legacy:
    remap("compiled.jar","intermediary.jar","named","intermediary",*extra,"named.jar","fapi.jar","--mixin")
with zipfile.ZipFile("intermediary.jar" if legacy else "compiled.jar") as compiled, zipfile.ZipFile(target["jar"],"w",8) as jar:
    for name in compiled.namelist():
        if name.endswith(".class"):
            jar.writestr(name,compiled.read(name))
    for folder in [root/"shared",root/"resources"/game]:
        for file in folder.rglob("*"):
            if file.is_file():
                jar.write(file,str(file.relative_to(folder)))
print(work/target["jar"])
