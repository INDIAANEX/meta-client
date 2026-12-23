"""Installs Meta Client as a profile in the official Minecraft Launcher (which handles sign-in)."""
import json, os, queue, shutil, sys, threading, urllib.parse, urllib.request
from pathlib import Path

MC = "1.21.11"
META = f"https://meta.fabricmc.net/v2/versions/loader/{MC}"

def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "meta-client-launcher/1.0"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return r.read()

def default_dir():
    if sys.platform == "win32": return Path(os.environ["APPDATA"]) / ".minecraft"
    if sys.platform == "darwin": return Path.home() / "Library/Application Support/minecraft"
    return Path.home() / ".minecraft"

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp"); tmp.write_bytes(data); tmp.replace(path)

def install(root, jar, log, get=fetch):
    profiles = root / "launcher_profiles.json"
    if not profiles.exists(): raise RuntimeError("Open the official Minecraft Launcher once, then try again.")
    if not jar.exists(): raise RuntimeError("Mod jar not found. Run 'gradle build' first.")
    log("Getting Fabric Loader")
    loader = next(v["loader"]["version"] for v in json.loads(get(META)) if v["loader"]["stable"])
    raw = get(f"{META}/{loader}/profile/json"); vid = json.loads(raw)["id"]
    write(root / "versions" / vid / f"{vid}.json", raw)
    log("Getting Fabric API")
    q = urllib.parse.urlencode({"game_versions": json.dumps([MC]), "loaders": '["fabric"]'})
    versions = json.loads(get(f"https://api.modrinth.com/v2/project/fabric-api/version?{q}"))
    f = versions[0]["files"][0]
    api = get(f["url"])
    game = root / "meta-client"; mods = game / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    for old in [*mods.glob("fabric-api-*.jar"), *mods.glob("meta-client-*.jar")]: old.unlink()
    write(mods / f["filename"], api); shutil.copy(jar, mods / jar.name)
    log("Adding launcher profile")
    data = json.loads(profiles.read_text("utf-8"))
    shutil.copy(profiles, profiles.with_suffix(".backup.json"))
    data.setdefault("profiles", {})["meta-client"] = {"name": "Meta Client", "type": "custom",
        "lastVersionId": vid, "gameDir": str(game), "icon": "Diamond_Block"}
    write(profiles, json.dumps(data, indent=2).encode())
    log("Done. Restart the Minecraft Launcher and pick Meta Client.")

def main():
    import tkinter as tk
    root = tk.Tk(); root.title("Meta Client"); root.geometry("420x230"); root.configure(bg="#13131c")
    q = queue.Queue()
    tk.Label(root, text="Meta Client", font=("Segoe UI", 24, "bold"), bg="#13131c", fg="#7c6cff").pack(pady=18)
    status = tk.Label(root, text=f"Version 1.1.0 for Minecraft {MC}", bg="#13131c", fg="#f0f0f8", wraplength=380)
    def work():
        try: install(default_dir(), Path(__file__).resolve().parent.parent / "build/libs/meta-client-1.1.0.jar", q.put)
        except Exception as e: q.put(f"Install failed: {e}")
        q.put(None)
    def start():
        button.config(state="disabled"); threading.Thread(target=work, daemon=True).start()
    def poll():
        while not q.empty():
            m = q.get()
            if m is None: button.config(state="normal")
            else: status.config(text=m)
        root.after(100, poll)
    button = tk.Button(root, text="Install or update", command=start, bg="#7c6cff", fg="white", relief="flat", padx=24, pady=8)
    button.pack(); status.pack(pady=18); poll(); root.mainloop()

if __name__ == "__main__": main()
