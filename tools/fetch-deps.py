#!/usr/bin/env python3
"""fetch-deps.py — unduh closure dependensi Maven via curl ke repo Maven lokal.

Dipakai untuk membuktikan Jalur A (Gradle --offline + repo lokal) di VM yang
memblokir SEMUA soket TCP dari proses Java: Gradle/AGP tidak bisa mengunduh
apa pun sendiri, jadi seluruh closure dependensi diunduh di sini (curl TIDAK
terblokir) ke maven-local/ berstruktur maven2 standar.

Cara kerja
----------
1. Baca daftar root (group:artifact:version) dari file JSON --roots.
2. Untuk tiap artefak: unduh POM-nya (coba Google Maven dulu, lalu Maven
   Central), parse, lalu selesaikan model efektif Maven:
   - rantai parent POM (rekursif),
   - dependencyManagement, termasuk import BOM (scope=import, type=pom),
   - substitusi properti ${...} (termasuk dari parent),
   - relokasi (distributionManagement/relocation) bila ada.
3. Kumpulkan dependensi transitif scope compile+runtime (provided/test/
   system/optional dilewati — sama seperti yang dilakukan Gradle saat
   menyelesaikan compileClasspath), terapkan exclusions.
4. Ulangi sampai closure tertutup. SETIAP versi berbeda yang ditemui diunduh
   (Gradle memilih versi tertinggi saat ada konflik, jadi semua kandidat
   harus ada di repo lokal).
5. Unduh berkas artefak (.aar/.jar sesuai <packaging> di POM) + .pom + .sha1,
   verifikasi checksum. Untuk aapt2 juga unduh .module + jar classifier
   linux (AGP memilih varian aapt2 per-OS lewat Gradle Module Metadata).
6. Tulis manifest JSON (maven-local/MANIFEST.json) agar run berikutnya
   resumable (berkas yang sudah ada + sha1 cocok dilewati).

Pemakaian:
  python3 tools/fetch-deps.py --roots tools/roots-stage1.json
  python3 tools/fetch-deps.py --roots tools/roots-stage2.json
  python3 tools/fetch-deps.py --roots tools/roots-stage1.json --force  # unduh ulang

Keluar 0 bila semua artefak berhasil; keluar 1 bila ada yang gagal (daftar
kegagalan dicetak di akhir).
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import threading
from concurrent.futures import ThreadPoolExecutor, as_completed
from xml.etree import ElementTree as ET

GOOGLE = ("google", "https://dl.google.com/dl/android/maven2")
CENTRAL = ("central", "https://repo.maven.apache.org/maven2")
REPOS = [GOOGLE, CENTRAL]

# Artefak yang butuh berkas tambahan di luar .pom + artefak utama.
# aapt2: POM-nya packaging=pom (TIDAK dideklarasikan sebagai dependensi di
# POM AGP — AGP membentuk koordinatnya sendiri dari nomor build yang sama
# dengan aapt2-proto, yaitu 8.5.2-11315950), dan binernya adalah jar
# classifier per-OS (aapt2-<v>-linux.jar). Tidak ada .module untuk aapt2.
EXTRA_MODULES = set()
EXTRA_CLASSIFIERS = {"com.android.tools.build:aapt2": ["linux"]}

CURL_BASE = ["curl", "-sSL", "--retry", "3", "--retry-delay", "2",
             "--connect-timeout", "30", "--max-time", "300"]

# ---------------------------------------------------------------- util


def log(msg):
    print(f"[fetch-deps] {msg}", flush=True)


def sha1_of(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def curl_download(url, dest):
    """Unduh url -> dest via curl. Return True bila HTTP 2xx dan berkas ada."""
    tmp = dest + ".tmp"
    cmd = CURL_BASE + ["-f", "-o", tmp, url]
    r = subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if r.returncode != 0 or not os.path.exists(tmp) or os.path.getsize(tmp) == 0:
        if os.path.exists(tmp):
            os.remove(tmp)
        return False
    os.replace(tmp, dest)
    return True


def curl_fetch_text(url):
    """Ambil url sebagai teks (untuk .sha1 / maven-metadata). None bila gagal."""
    r = subprocess.run(CURL_BASE + ["-f", url], capture_output=True, text=True)
    if r.returncode != 0:
        return None
    return r.stdout.strip()


# ---------------------------------------------------------------- POM


def _local(tag):
    return tag.split("}", 1)[-1] if "}" in tag else tag


def _kids(elem, name):
    return [c for c in list(elem) if _local(c.tag) == name]


def _kid(elem, name):
    for c in list(elem):
        if _local(c.tag) == name:
            return c
    return None


def _text(elem, name, default=None):
    c = _kid(elem, name)
    if c is None or c.text is None:
        return default
    return c.text.strip()


class Pom:
    def __init__(self, group, artifact, version, packaging, props, dep_mgmt,
                 deps, parent, repo):
        self.group = group
        self.artifact = artifact
        self.version = version
        self.packaging = packaging or "jar"
        self.props = props            # dict str->str (sudah termasuk warisan)
        self.dep_mgmt = dep_mgmt      # dict (g,a) -> version, first-wins
        self.deps = deps              # list dict, sudah efektif (warisan parent)
        self.parent = parent          # (g,a,v) atau None
        self.repo = repo              # ("google"|"central", base_url)
        # Diisi dari Gradle Module Metadata (.module) bila ada — lihat
        # Resolver.load_module: dependensi + constraint versi per varian,
        # serta berkas artefak per varian (mis. jar classifier gradle85
        # pada plugin Kotlin — Gradle 8.11 memilih varian itu).
        self.module_deps = []
        self.module_constraints = []
        self.module_files = []       # list (ext, classifier)
        self.module_available_at = []  # list (g,a,v) modul platform KMP


class Resolver:
    def __init__(self, repo_dir):
        self.repo_dir = repo_dir
        self.pom_cache = {}           # (g,a,v) -> Pom (efektif)
        self.pom_repo = {}            # (g,a,v) -> repo tempat POM ditemukan
        self.module_cache = {}        # (g,a,v) -> dict .module / None
        self.module_exists = {}       # (g,a,v) -> bool
        self.lock = threading.Lock()
        self.metadata_cache = {}      # (repo_name, g, a) -> [versions]

    # -- path repo lokal -------------------------------------------------
    def gav_dir(self, g, a, v):
        return os.path.join(self.repo_dir, *g.split("."), a, v)

    def gav_file(self, g, a, v, ext, classifier=None):
        base = f"{a}-{v}" + (f"-{classifier}" if classifier else "") + ext
        return os.path.join(self.gav_dir(g, a, v), base)

    # -- unduhan ---------------------------------------------------------
    def download(self, g, a, v, ext, classifier=None):
        """Unduh satu berkas dari repo pertama yang menyediakannya.
        Return (repo_name, path) atau (None, None)."""
        dest = self.gav_file(g, a, v, ext, classifier)
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            return ("cached", dest)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        rel = "/".join([*g.split("."), a, v,
                        os.path.basename(dest)])
        for name, base in REPOS:
            if curl_download(f"{base}/{rel}", dest):
                return (name, dest)
        return (None, None)

    def download_sha1(self, g, a, v, ext, classifier=None):
        rel = "/".join([*g.split("."), a, v,
                        os.path.basename(self.gav_file(g, a, v, ext, classifier))])
        for name, base in REPOS:
            txt = curl_fetch_text(f"{base}/{rel}.sha1")
            if txt:
                return txt.split()[0].lower()
        return None

    def verify(self, g, a, v, ext, classifier=None):
        """Verifikasi sha1 berkas lokal terhadap repo. True bila cocok /
        bila repo tidak menyediakan .sha1 (dicatat sebagai unverified)."""
        path = self.gav_file(g, a, v, ext, classifier)
        want = self.download_sha1(g, a, v, ext, classifier)
        if want is None:
            return "no-sha1"
        return "ok" if sha1_of(path) == want else "MISMATCH"

    # -- metadata (untuk version range) ----------------------------------
    def list_versions(self, repo_name, g, a):
        if repo_name == "cached":
            # POM sudah ada di disk dari run sebelumnya: repo asalnya tidak
            # tercatat, jadi gabungkan metadata kedua repo.
            versions = set()
            for name, _ in REPOS:
                versions.update(self.list_versions(name, g, a))
            return sorted(versions)
        key = (repo_name, g, a)
        if key in self.metadata_cache:
            return self.metadata_cache[key]
        base = dict(REPOS)[repo_name]
        rel = "/".join([*g.split("."), a, "maven-metadata.xml"])
        txt = curl_fetch_text(f"{base}/{rel}")
        versions = []
        if txt:
            try:
                root = ET.fromstring(txt)
                for v in root.iter():
                    if _local(v.tag) == "version" and v.text:
                        versions.append(v.text.strip())
            except ET.ParseError:
                pass
        self.metadata_cache[key] = versions
        return versions

    def resolve_range(self, g, a, version, repo_name):
        """Selesaikan version range Maven -> versi konkret tertinggi."""
        m = re.match(r"^([\[\(])([^,]*),([^\)\]]*)([\]\)])$", version.strip())
        if not m:
            if version.startswith("[") and version.endswith("]"):
                return version[1:-1]  # [1.2.3] = versi eksak
            return version
        lo_b, lo, hi, hi_b = m.group(1), m.group(2).strip(), m.group(3).strip(), m.group(4)
        versions = self.list_versions(repo_name, g, a)
        if not versions:
            raise RuntimeError(f"tidak bisa list versi untuk range {g}:{a}:{version}")

        def key(v):
            # urutan versi sederhana: pisah angka/huruf
            parts = re.split(r"[.\-+]", v)
            out = []
            for p in parts:
                out.append((0, int(p), "") if p.isdigit() else (1, 0, p))
            return out

        cands = []
        for v in versions:
            if lo and (key(v) < key(lo) or (lo_b == "(" and key(v) == key(lo))):
                continue
            if hi and (key(v) > key(hi) or (hi_b == ")" and key(v) == key(hi))):
                continue
            cands.append(v)
        if not cands:
            raise RuntimeError(f"range {g}:{a}:{version} tidak cocok dengan versi apa pun")
        return sorted(cands, key=key)[-1]

    # -- Gradle Module Metadata (.module) -----------------------------------
    # Bila sebuah artefak menerbitkan .module, Gradle MEMAKAI metadata itu
    # (bukan POM) saat menyelesaikan dependensi — termasuk dependencyConstraints
    # "atomic group" AndroidX (mis. collection-jvm:1.4.0 mewajibkan
    # collection-ktx:1.4.0). Tanpa .module, Gradle hanya melihat POM:
    # ui-unit-android:1.7.0 meminta collection-ktx:1.2.0, sementara
    # collection-jvm:1.4.0 berisi kelas yang sama -> "Duplicate class" saat dex.
    # Karena itu .module diunduh untuk SEMUA artefak, dan isinya ikut
    # menentukan closure (dependensi + constraint versi).
    def load_module(self, g, a, v):
        key = (g, a, v)
        with self.lock:
            if key in self.module_cache:
                return self.module_cache[key]
        repo_name, path = self.download(g, a, v, ".module")
        data = None
        if repo_name is not None:
            try:
                with open(path) as f:
                    data = json.load(f)
            except Exception as e:
                log(f"PERINGATAN: .module rusak {g}:{a}:{v}: {e}")
                data = None
        with self.lock:
            self.module_cache[key] = data
            self.module_exists[key] = data is not None
        return data

    def _parse_module(self, module, repo_name, artifact, version):
        """Ambil (deps, constraints, files, available_at) dari .module.

        Hanya varian api/runtime (bukan sources). Versi bisa berupa
        requires/strictly/prefers, atau string polos; range diselesaikan
        seperti pada POM. files = berkas artefak per varian yang namanya
        membawa classifier (mis. <a>-<v>-gradle85.jar) — berkas tanpa
        classifier (= artefak utama) tidak dicantumkan. available_at =
        modul platform yang ditunjuk varian KMP (mis. common
        kotlinx-serialization-json -> -android); Gradle mengikuti penunjuk
        itu saat menyelesaikan untuk consumer Android, jadi modul tujuan
        harus ada di repo lokal.
        """
        deps, constraints, files, available_at = [], [], [], []
        if not module:
            return deps, constraints, files, available_at
        base_prefix = f"{artifact}-{version}"
        for variant in module.get("variants", []):
            name = variant.get("name", "")
            avail = variant.get("available-at")
            if avail and avail.get("group") and avail.get("module"):
                target = (avail["group"], avail["module"],
                          avail.get("version") or version)
                if target not in available_at:
                    available_at.append(target)
            if "ources" in name:
                continue
            if "untime" not in name and "piElements" not in name:
                continue
            for f in variant.get("files", []):
                fname = f.get("name", "")
                if not fname or fname == f"{base_prefix}.jar" or fname == f"{base_prefix}.aar":
                    continue
                if fname.startswith(base_prefix + "-") and "." in fname:
                    stem, ext = fname.rsplit(".", 1)
                    clf = stem[len(base_prefix) + 1:]
                    if clf and ("." + ext, clf) not in files:
                        files.append(("." + ext, clf))
            for d in variant.get("dependencies", []):
                ver = d.get("version", {})
                v = ver if isinstance(ver, str) else (
                    ver.get("requires") or ver.get("strictly") or ver.get("prefers"))
                if not v or not d.get("group") or not d.get("module"):
                    continue
                v = self.resolve_range(d["group"], d["module"], v, repo_name)
                excl = {(e.get("group", "*"), e.get("module", "*"))
                        for e in d.get("excludes", [])}
                deps.append({"group": d["group"], "artifact": d["module"],
                             "version": v, "exclusions": excl})
            for c in variant.get("dependencyConstraints", []):
                ver = c.get("version", {})
                v = ver if isinstance(ver, str) else (
                    ver.get("requires") or ver.get("strictly") or ver.get("prefers"))
                if not v or not c.get("group") or not c.get("module"):
                    continue
                v = self.resolve_range(c["group"], c["module"], v, repo_name)
                constraints.append((c["group"], c["module"], v))
        return deps, constraints, files, available_at

    # -- parsing POM ------------------------------------------------------
    def _sub_props(self, text, props, depth=0):
        if text is None or "${" not in text or depth > 10:
            return text
        def repl(m):
            k = m.group(1)
            return props.get(k, m.group(0))
        return self._sub_props(re.sub(r"\$\{([^}]+)\}", repl, text), props, depth + 1)

    def load_pom(self, g, a, v):
        """Muat + selesaikan POM efektif (parent, BOM, properti)."""
        key = (g, a, v)
        with self.lock:
            if key in self.pom_cache:
                return self.pom_cache[key]
        repo_name, pom_path = self.download(g, a, v, ".pom")
        if repo_name is None:
            raise RuntimeError(f"POM tidak ditemukan di repo mana pun: {g}:{a}:{v}")
        with self.lock:
            self.pom_repo[key] = repo_name
        try:
            root = ET.parse(pom_path).getroot()
        except ET.ParseError as e:
            raise RuntimeError(f"POM rusak {g}:{a}:{v}: {e}")

        parent = None
        parent_pom = None
        p_elem = _kid(root, "parent")
        if p_elem is not None:
            pg, pa, pv = (_text(p_elem, "groupId"), _text(p_elem, "artifactId"),
                          _text(p_elem, "version"))
            if pg and pa and pv:
                parent = (pg, pa, pv)
                parent_pom = self.load_pom(pg, pa, pv)

        # properti: parent dulu, lalu POM ini (POM ini menang)
        props = dict(parent_pom.props) if parent_pom else {}
        props_elem = _kid(root, "properties")
        if props_elem is not None:
            for c in list(props_elem):
                if c.text is not None:
                    props[_local(c.tag)] = c.text.strip()
        group = _text(root, "groupId") or (parent_pom.group if parent_pom else g)
        artifact = _text(root, "artifactId") or a
        version = _text(root, "version") or (parent_pom.version if parent_pom else v)
        # PENTING: pakai assignment langsung, BUKAN setdefault — props hasil
        # salinan parent sudah berisi project.groupId/version MILIK PARENT
        # (mis. org.sonatype.oss:oss-parent:9). Bila dibiarkan, ${project.version}
        # di dependencyManagement POM ini terselesaikan ke versi parent
        # (mis. io.netty:netty-common:9, httpclient:18) — koordinat fiktif.
        props["project.groupId"] = group
        props["project.artifactId"] = artifact
        props["project.version"] = version
        if parent_pom:
            props["project.parent.groupId"] = parent_pom.group
            props["project.parent.artifactId"] = parent_pom.artifact
            props["project.parent.version"] = parent_pom.version
        # substitusi properti yang merujuk properti lain (satu putaran tambahan)
        for _ in range(3):
            changed = False
            for k, val in list(props.items()):
                nv = self._sub_props(val, props)
                if nv != val:
                    props[k] = nv
                    changed = True
            if not changed:
                break

        # dependencyManagement: parent dulu (kalah), lalu POM ini (menang);
        # import BOM diproses sesuai urutan deklarasi, first-wins antar BOM.
        dep_mgmt = {}
        if parent_pom:
            dep_mgmt.update(parent_pom.dep_mgmt)
        dm = _kid(root, "dependencyManagement")
        if dm is not None:
            deps_elem = _kid(dm, "dependencies")
            if deps_elem is not None:
                for d in _kids(deps_elem, "dependency"):
                    dg = self._sub_props(_text(d, "groupId"), props)
                    da = self._sub_props(_text(d, "artifactId"), props)
                    dv = self._sub_props(_text(d, "version"), props)
                    scope = _text(d, "scope", "compile")
                    dtype = _text(d, "type", "jar")
                    if scope == "import" and dtype == "pom" and dg and da and dv:
                        bom = self.load_pom(dg, da, self.resolve_range(dg, da, dv, repo_name))
                        for k2, v2 in bom.dep_mgmt.items():
                            dep_mgmt.setdefault(k2, v2)
                    elif dg and da and dv:
                        dep_mgmt[(dg, da)] = dv  # POM ini menang atas parent

        # dependensi: warisan parent (kalah) + POM ini (menang, dedup per g:a)
        eff_deps = {}
        if parent_pom:
            for d in parent_pom.deps:
                eff_deps[(d["group"], d["artifact"])] = d
        deps_elem = _kid(root, "dependencies")
        if deps_elem is not None:
            for d in _kids(deps_elem, "dependency"):
                dg = self._sub_props(_text(d, "groupId"), props)
                da = self._sub_props(_text(d, "artifactId"), props)
                dv = self._sub_props(_text(d, "version"), props)
                if not dg or not da:
                    continue
                if dv is None:
                    dv = dep_mgmt.get((dg, da))
                if dv is None:
                    log(f"PERINGATAN: {g}:{a}:{v} butuh {dg}:{da} tanpa versi "
                        f"(tidak ada di dependencyManagement) — dilewati")
                    continue
                dv = self.resolve_range(dg, da, dv, repo_name)
                excl = set()
                ex_elem = _kid(d, "exclusions")
                if ex_elem is not None:
                    for ex in _kids(ex_elem, "exclusion"):
                        eg, ea = _text(ex, "groupId"), _text(ex, "artifactId")
                        if eg and ea:
                            excl.add((eg, ea))
                eff_deps[(dg, da)] = {
                    "group": dg, "artifact": da, "version": dv,
                    "scope": _text(d, "scope", "compile"),
                    "type": _text(d, "type", "jar"),
                    "optional": _text(d, "optional", "false") == "true",
                    "classifier": _text(d, "classifier"),
                    "exclusions": excl,
                }

        packaging = _text(root, "packaging", "jar")

        # relokasi: POM ini hanya penunjuk ke koordinat baru
        dm_elem = _kid(root, "distributionManagement")
        reloc = _kid(dm_elem, "relocation") if dm_elem is not None else None
        if reloc is not None:
            rg = self._sub_props(_text(reloc, "groupId"), props) or group
            ra = self._sub_props(_text(reloc, "artifactId"), props) or artifact
            rv = self._sub_props(_text(reloc, "version"), props) or version
            log(f"relokasi: {g}:{a}:{v} -> {rg}:{ra}:{rv}")
            target = self.load_pom(rg, ra, rv)
            with self.lock:
                self.pom_cache[key] = target
            return target

        pom = Pom(group, artifact, version, packaging, props, dep_mgmt,
                  list(eff_deps.values()), parent, repo_name)
        # .module TIDAK dimuat di sini (sinkron = lambat: 1 curl per POM).
        # Diproses paralel per ronde di collect_closure (process_modules).
        with self.lock:
            self.pom_cache[key] = pom
        return pom


# ---------------------------------------------------------------- closure

def _matches_excl(patterns, g, a):
    for (pg, pa) in patterns:
        if (pg == "*" or pg == g) and (pa == "*" or pa == a):
            return True
    return False


def collect_closure(resolver, roots, include_test_scope=False):
    """BFS atas POM: kembalikan dict (g,a,v) -> Pom + daftar root yang gagal.

    Semantik exclusions Maven yang benar: <exclusions> pada sebuah
    <dependency> D berarti "saat menyelesaikan D, abaikan dependensi
    transitif D yang cocok dengan pola itu" — D SENDIRI tetap diunduh.
    (Versi lama skrip ini keliru melewati D bila ia membawa exclusion *:*
    — contoh: kotlin-reflect dari kotlin-compiler-embeddable — sehingga
    Gradle gagal "Could not find org.jetbrains.kotlin:kotlin-reflect".)
    Exclusions diwariskan ke bawah sepanjang jalur (frozenset per antrean).

    Penyelarasan BOM: Gradle menerapkan constraint versi dari BOM/platform
    (mis. compose-bom via platform()) ke SELURUH graf — dependensi transitif
    pun naik ke versi BOM (material-icons-core 1.6.0 di POM material3 ->
    1.7.0 karena compose-bom). Karena itu, setelah closure POM tertutup,
    untuk setiap (g,a) yang dibutuhkan, unduh JUGA semua versi yang
    dikelola dependencyManagement/BOM di POM mana pun yang termuat
    (fixpoint: versi BOM itu sendiri bisa menarik dependensi baru).
    """
    loaded = {}      # (g,a,v) yang diminta -> Pom (sudah termasuk relokasi)
    declared = {}    # (g,a) -> {versi} yang dideklarasikan sebagai dep
    failed = []      # POM yang gagal dan DIBUTUHKAN build (error)
    failed_avail = []  # POM available-at (varian platform KMP) yang tidak
    # diterbitkan upstream (mis. skiko-android:0.7.7) — peringatan saja:
    # Gradle untuk consumer Android tidak pernah memilih varian itu.
    failed_seen = set()
    warn_seen = set()

    # --include-test-scope: ikut sertakan dependensi scope=test (opt-in).
    # Default (Gradle-correct): scope test/provided/system dilewati, sama
    # seperti penyelesaian compileClasspath/testRuntimeClasspath Gradle —
    # dependensi scope=test sebuah library TIDAK transitif. Flag ini hanya
    # untuk kasus artefak yang menyembunyikan dep runtime di scope test.
    skipped_scopes = ("provided", "system") if include_test_scope \
        else ("test", "provided", "system")

    def bfs(queue):
        seen_expansions = set()
        while queue:
            g, a, v, excl, is_avail = queue.pop(0)
            if (g, a, v) not in loaded:
                try:
                    loaded[(g, a, v)] = resolver.load_pom(g, a, v)
                except Exception as e:
                    if is_avail:
                        if (g, a, v) not in warn_seen and (g, a, v) not in failed_seen:
                            warn_seen.add((g, a, v))
                            failed_avail.append((g, a, v, str(e)))
                    elif (g, a, v) not in failed_seen:
                        failed_seen.add((g, a, v))
                        failed.append((g, a, v, str(e)))
                        # naikkan peringatan menjadi error bila pernah dicatat
                        failed_avail[:] = [f for f in failed_avail if f[:3] != (g, a, v)]
                    continue
            pom = loaded[(g, a, v)]
            exp_key = (g, a, v, excl)
            if exp_key in seen_expansions:
                continue
            seen_expansions.add(exp_key)
            # Dependensi dari POM + dari .module (Gradle memakai .module
            # sebagai pengganti POM bila ada; gabungan keduanya = superset
            # aman — Gradle sendiri yang memilih di antara kandidat versi).
            all_deps = list(pom.deps) + [
                {"group": d["group"], "artifact": d["artifact"],
                 "version": d["version"], "scope": "runtime",
                 "type": "jar", "optional": False, "classifier": None,
                 "exclusions": d["exclusions"]}
                for d in pom.module_deps]
            for d in all_deps:
                if d.get("version") in ("unspecified", ""):
                    # POM Compose 1.8.0 (dan sejenisnya) menulis
                    # <version>unspecified</version> untuk dep KMP-common
                    # (kotlin-stdlib / kotlin-stdlib-common): itu BUKAN
                    # koordinat nyata — tidak ada repo yang bisa
                    # menyediakannya. Gradle sendiri memakai .module
                    # (yang tidak memuat dep ini) dan mengabaikannya.
                    # Lewati di sini supaya fetch tidak gagal karenanya.
                    continue
                if d["optional"] or d["scope"] in skipped_scopes:
                    continue
                if d["classifier"] or d["type"] in ("test-jar",):
                    continue
                if _matches_excl(excl, d["group"], d["artifact"]):
                    continue
                declared.setdefault((d["group"], d["artifact"]), set()).add(d["version"])
                new_excl = excl | frozenset(d["exclusions"])
                queue.append((d["group"], d["artifact"], d["version"], new_excl, False))

    queue = [(g, a, v, frozenset(), False) for (g, a, v) in roots]
    module_done = set()   # (g,a,v) yang .module-nya sudah diproses
    while True:
        bfs(queue)
        # -- fase .module (paralel): untuk artefak baru yang termuat --
        fresh = [k for k in loaded if k not in module_done]
        if fresh:
            for k in fresh:
                module_done.add(k)
            # Unduh + parse .module paralel (16 worker); yang sudah ada di
            # disk (run sebelumnya) langsung ter-cache oleh download().
            def _mod_job(k):
                g, a, v = k
                pom = loaded[k]
                module = resolver.load_module(g, a, v)
                (pom.module_deps, pom.module_constraints, pom.module_files,
                 pom.module_available_at) = \
                    resolver._parse_module(module, pom.repo, a, v)
                return k
            with ThreadPoolExecutor(max_workers=16) as ex:
                list(ex.map(_mod_job, fresh))
            # Dependensi .module ikut antre BFS; constraint-nya masuk ke
            # managed pada iterasi berikut (bersama dep_mgmt/BOM).
            queue = []
            for k in fresh:
                pom = loaded[k]
                for d in pom.module_deps:
                    declared.setdefault((d["group"], d["artifact"]), set()).add(d["version"])
                    queue.append((d["group"], d["artifact"], d["version"], frozenset(), False))
                # Modul platform KMP yang ditunjuk available-at (Gradle
                # mengikuti penunjuk ini untuk consumer Android).
                for (ag, aa, av) in pom.module_available_at:
                    declared.setdefault((ag, aa), set()).add(av)
                    queue.append((ag, aa, av, frozenset(), True))
            continue
        # -- fixpoint versi: BOM/dependencyManagement + constraint .module --
        managed = {}
        for pom in loaded.values():
            for (ga, v) in pom.dep_mgmt.items():
                managed.setdefault(ga, set()).add(v)
            for (mg, ma, mv) in pom.module_constraints:
                managed.setdefault((mg, ma), set()).add(mv)
        extra = [(g, a, v, frozenset(), False)
                 for (g, a), vs in declared.items()
                 for v in managed.get((g, a), set())
                 if (g, a, v) not in loaded]
        if not extra:
            break
        queue = extra
    wanted = {(p.group, p.artifact, p.version): p for p in loaded.values()}
    return wanted, failed, failed_avail


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--roots", required=True, help="file JSON daftar root")
    ap.add_argument("--repo", default=None,
                    help="dir repo lokal (default: <script>/../maven-local)")
    ap.add_argument("--force", action="store_true", help="unduh ulang semua")
    ap.add_argument("--include-test-scope", action="store_true",
                    help="ikut sertakan dependensi scope=test dalam closure "
                         "(opt-in; default dilewati seperti Gradle)")
    ap.add_argument("--workers", type=int, default=8)
    args = ap.parse_args()

    here = os.path.dirname(os.path.abspath(__file__))
    repo_dir = args.repo or os.path.join(os.path.dirname(here), "maven-local")
    os.makedirs(repo_dir, exist_ok=True)

    with open(args.roots) as f:
        roots_data = json.load(f)
    roots = [(r["group"], r["artifact"], r["version"]) for r in roots_data]
    log(f"roots: {len(roots)} dari {args.roots} -> repo {repo_dir}")

    resolver = Resolver(repo_dir)
    wanted, failed, failed_avail = collect_closure(
        resolver, roots, include_test_scope=args.include_test_scope)
    log(f"closure: {len(wanted)} artefak unik (POM terunduh), gagal: {len(failed)}"
        f", peringatan available-at: {len(failed_avail)}")
    for g, a, v, e in failed:
        log(f"  GAGAL POM {g}:{a}:{v}: {e}")
    for g, a, v, e in failed_avail:
        log(f"  PERINGATAN available-at {g}:{a}:{v}: {e}")

    # --- unduh berkas artefak (paralel) ---
    manifest_path = os.path.join(repo_dir, "MANIFEST.json")
    manifest = {}
    if os.path.exists(manifest_path) and not args.force:
        try:
            with open(manifest_path) as f:
                # MANIFEST.json menyimpan {"roots","artifacts","files"}; yang
                # dipakai untuk resume hanyalah entri "files". Saring hanya
                # entri berkas (dict ber-sha1) — run lama sempat menulis
                # kunci "roots"/"artifacts" bersarang di dalam "files".
                raw = json.load(f).get("files", {})
                manifest = {k: v for k, v in raw.items()
                            if isinstance(v, dict) and "sha1" in v}
        except Exception:
            manifest = {}

    jobs = []  # (g,a,v,ext,classifier)
    module_file_jobs = set()  # job berkas per-varian .module (peringatan bila 404)
    for (g, a, v), pom in sorted(wanted.items()):
        ga_key = f"{g}:{a}"
        gav_key = f"{g}:{a}:{v}"
        # Classifier tambahan (mis. aapt2-linux.jar) tetap diunduh walau
        # packaging=pom, karena binernya memang hanya ada sebagai classifier.
        for clf in EXTRA_CLASSIFIERS.get(ga_key, []):
            jobs.append((g, a, v, ".jar", clf))
        # .module sudah diunduh saat discovery (bila diterbitkan upstream);
        # Gradle memakainya sebagai pengganti POM, jadi harus ada di repo.
        if resolver.module_exists.get((g, a, v)):
            jobs.append((g, a, v, ".module", None))
        # Berkas per-varian dari .module (mis. jar classifier gradle85
        # pada plugin Kotlin — Gradle 8.11 memilih varian itu).
        for (mext, mclf) in pom.module_files:
            job = (g, a, v, mext, mclf)
            jobs.append(job)
            module_file_jobs.add(job)
        if pom.packaging == "pom":
            continue
        # Ekstensi berkas mengikuti packaging: aar/.aar, klib/.klib
        # (artefak native Kotlin Multiplatform — ikut diunduh agar repo
        # lengkap, walau build Android tidak pernah memilihnya), sisanya .jar.
        ext = {"aar": ".aar", "klib": ".klib"}.get(pom.packaging, ".jar")
        jobs.append((g, a, v, ext, None))
        if gav_key in EXTRA_MODULES:
            jobs.append((g, a, v, ".module", None))

    def already_ok(job):
        g, a, v, ext, clf = job
        path = resolver.gav_file(g, a, v, ext, clf)
        if args.force or not os.path.exists(path) or os.path.getsize(path) == 0:
            return False
        entry = manifest.get(f"{g}:{a}:{v}:{ext}:{clf or ''}")
        if entry and entry.get("sha1") == sha1_of(path):
            return True
        return False

    todo = [j for j in jobs if not already_ok(j)]
    log(f"berkas artefak: {len(jobs)} dibutuhkan, {len(todo)} perlu diunduh, "
        f"{len(jobs) - len(todo)} sudah ada (manifest cocok)")
    errors = []
    warnings = []

    def do_job(job):
        g, a, v, ext, clf = job
        repo_name, path = resolver.download(g, a, v, ext, clf)
        if repo_name is None:
            return (job, f"tidak ditemukan di repo mana pun")
        status = resolver.verify(g, a, v, ext, clf)
        if status == "MISMATCH":
            return (job, "SHA1 TIDAK COCOK")
        with threading.Lock():
            manifest[f"{g}:{a}:{v}:{ext}:{clf or ''}"] = {
                "group": g, "artifact": a, "version": v, "ext": ext,
                "classifier": clf, "repo": repo_name,
                "sha1": sha1_of(path), "sha1_status": status,
                "bytes": os.path.getsize(path),
            }
        return (job, None)

    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        futs = {ex.submit(do_job, j): j for j in todo}
        done = 0
        for fut in as_completed(futs):
            job, err = fut.result()
            done += 1
            if err:
                if job in module_file_jobs:
                    # Berkas per-varian .module yang tidak ada di repo:
                    # peringatan saja (mungkin varian untuk platform/Gradle
                    # lain); build nanti yang membuktikan bila dibutuhkan.
                    warnings.append((job, err))
                    log(f"  PERINGATAN {job[0]}:{job[1]}:{job[2]}{job[3]}: {err}")
                else:
                    errors.append((job, err))
                    log(f"  GAGAL {job[0]}:{job[1]}:{job[2]}{job[3]}: {err}")
            if done % 50 == 0:
                log(f"  ... {done}/{len(todo)} berkas")

    # berkas yang sudah ada tapi belum di manifest: lengkapi entrinya
    for job in jobs:
        g, a, v, ext, clf = job
        k = f"{g}:{a}:{v}:{ext}:{clf or ''}"
        if k not in manifest:
            path = resolver.gav_file(g, a, v, ext, clf)
            if os.path.exists(path) and os.path.getsize(path) > 0:
                manifest[k] = {"group": g, "artifact": a, "version": v,
                               "ext": ext, "classifier": clf,
                               "repo": resolver.pom_repo.get((g, a, v), "?"),
                               "sha1": sha1_of(path), "sha1_status": "no-sha1",
                               "bytes": os.path.getsize(path)}

    with open(manifest_path, "w") as f:
        json.dump({"roots": roots_data,
                   "artifacts": sorted(wanted.keys()),
                   "files": manifest}, f, indent=1, sort_keys=True)

    total_bytes = sum(e["bytes"] for e in manifest.values())
    log(f"SELESAI: {len(wanted)} artefak, {len(manifest)} berkas, "
        f"{total_bytes / 1e6:.1f} MB, gagal: {len(failed)} POM + {len(errors)} berkas, "
        f"peringatan berkas varian: {len(warnings)}")
    if warnings:
        log("PERINGATAN BERKAS VARIAN (.module) YANG TIDAK DITEMUKAN:")
        for (g, a, v, ext, clf), e in warnings:
            log(f"  {g}:{a}:{v}{ext} (clf={clf}): {e}")
    if failed or errors:
        log("RINCIAN KEGAGALAN:")
        for g, a, v, e in failed:
            log(f"  POM {g}:{a}:{v}: {e}")
        for (g, a, v, ext, clf), e in errors:
            log(f"  FILE {g}:{a}:{v}{ext} (clf={clf}): {e}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
