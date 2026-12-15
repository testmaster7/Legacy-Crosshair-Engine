"""Rebuild from pinned Mojang and Fabric artifacts with JDK 25 and Python 3.10+."""
import concurrent.futures, hashlib, json, os, pathlib, shutil, subprocess, zipfile

Path = pathlib.Path
root = Path(__file__).resolve().parent
os.chdir(root)
deps = json.loads(Path("dependencies.json").read_text())
Path("build").mkdir(exist_ok=True)
os.chdir("build")

def fetch(item):
    path, (url, digest) = item
    target = Path(path)
    target.parent.mkdir(exist_ok=True)
    if not target.exists():
        subprocess.run(["curl", "-fsSL", "--retry", "3", "-o", path, url], check=True)
    if hashlib.sha256(target.read_bytes()).hexdigest() != digest:
        target.unlink()
        raise ValueError("Checksum mismatch: " + path)

with concurrent.futures.ThreadPoolExecutor(6) as pool:
    list(pool.map(fetch, deps.items()))

def run(*args):
    subprocess.run(args, check=True)

api = next(Path("loader").glob("fabric-api-*.jar"))
shutil.rmtree("modules",ignore_errors=True)
Path("modules").mkdir()
with zipfile.ZipFile(api) as bundle:
    for name in bundle.namelist():
        if name.startswith("META-INF/jars/") and name.endswith(".jar"):
            Path("modules",Path(name).name).write_bytes(bundle.read(name))
with zipfile.ZipFile(next(Path("loader").glob("fabric-loader-*.jar"))) as loader:
    extra = next(n for n in loader.namelist() if n.endswith(".jar") and "mixinextras" in n)
    Path("modules/extra.jar").write_bytes(loader.read(extra))
cp = os.pathsep.join(["modules/*","lib/*","loader/*","optional/*"])
shutil.rmtree("classes",ignore_errors=True)
for root in ("main","client"):
    resources = Path("../src",root,"resources")
    if resources.exists():
        shutil.copytree(resources,"classes",dirs_exist_ok=True)
for doc in ("LICENSE","NOTICE"):
    if Path("..",doc).exists():
        shutil.copy(Path("..",doc),"classes")
sources = [p for root in ("main","client") for p in Path("../src",root,"java").rglob("*.java")]
run("javac","--release","25","-encoding","UTF-8","-proc:none","-cp",cp,"-d","classes",*sorted(sources))
name = "legacy-crosshair-engine-1.0.0+26.3.jar"
run("jar","cf",name,"-C","classes",".")
print("Built",Path(name).resolve())
