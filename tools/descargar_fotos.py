#!/usr/bin/env python3
"""
Descarga fotos referenciales de animales desde Wikimedia Commons y las deja dentro del proyecto
para que queden empaquetadas en el APK (así la app las muestra sin internet).

- Solo acepta fotos JPEG cuya licencia sea CC0 o dominio público (no requieren atribución legal).
- Si no encuentra una foto válida para una especie, no hace nada: la app usa el emoji.
- Puedes fijar una foto concreta en tools/fotos_fijas.json, por ejemplo:
      {"vaca": "File:Holstein cow.jpg"}
  (las fijas se aceptan con cualquier licencia; la licencia queda anotada en los créditos).

Salidas:
  app/src/main/res/drawable-nodpi/especie_<id>.jpg
  app/src/main/assets/creditos_fotos.txt
"""
import html
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

API = "https://commons.wikimedia.org/w/api.php"
USER_AGENT = "GestrometroAnimal-build/2.1 (build script for an Android app; contact: repository owner)"

RAIZ = Path(__file__).resolve().parent.parent
CARPETA_FOTOS = RAIZ / "app/src/main/res/drawable-nodpi"
CARPETA_ASSETS = RAIZ / "app/src/main/assets"
ARCHIVO_FIJAS = RAIZ / "tools/fotos_fijas.json"

# id -> (nombre, búsquedas, palabras que debe contener el título del archivo)
ESPECIES = {
    "vaca": ("Vaca", ["cow", "dairy cow", "cattle"], ["cow", "cattle", "holstein", "bos taurus", "heifer"]),
    "caballo": ("Caballo (Yegua)", ["horse", "mare", "domestic horse"], ["horse", "mare", "equus caballus", "stallion", "foal"]),
    "burra": ("Burra", ["donkey", "burro", "Equus asinus"], ["donkey", "burro", "asinus", "equus asinus"]),
    "cerda": ("Cerda", ["pig", "sow", "domestic pig"], ["pig", "sow", "swine", "sus scrofa", "piglet"]),
    "oveja": ("Oveja", ["sheep", "ewe", "domestic sheep"], ["sheep", "ewe", "ovis aries", "lamb"]),
    "cabra": ("Cabra / Chiva", ["goat", "domestic goat"], ["goat", "capra"]),
    "coneja": ("Coneja", ["rabbit", "domestic rabbit"], ["rabbit", "oryctolagus", "bunny"]),
    "perra": ("Perra", ["dog", "domestic dog"], ["dog", "canis lupus familiaris", "puppy"]),
    "gata": ("Gata", ["cat", "domestic cat"], ["cat", "felis catus", "kitten"]),
    "hamster": ("Hámster", ["hamster", "golden hamster"], ["hamster", "mesocricetus"]),
    "bufala": ("Búfala", ["water buffalo", "domestic water buffalo"], ["buffalo", "bubalus"]),
    "cuy": ("Cuy", ["guinea pig", "Cavia porcellus"], ["guinea pig", "cavia", "guineapig"]),
    "alpaca": ("Alpaca", ["alpaca", "Vicugna pacos"], ["alpaca", "vicugna"]),
}

# Títulos que no son una foto real del animal vivo.
EXCLUIR = re.compile(
    r"drawing|engraving|illustration|painting|skeleton|skull|\bmap\b|logo|icon|stamp|coin|statue|"
    r"sculpture|toy|plush|cartoon|lccn|museum|fossil|cave|relief|tapestry|mosaic|meat|steak|"
    r"cheese|milk|leather|wool|skin|taxiderm|\b1[0-8]\d\d\b|\b19[0-4]\d\b",
    re.IGNORECASE,
)
LICENCIA_LIBRE = re.compile(r"^(cc0|cc-?zero|public domain|pd\b|pdm)", re.IGNORECASE)


def pedir_json(params):
    url = API + "?" + urllib.parse.urlencode(params)
    for intento in range(4):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
            with urllib.request.urlopen(req, timeout=60) as r:
                return json.load(r)
        except urllib.error.HTTPError as e:
            if e.code in (429, 503):
                time.sleep(5 * (intento + 1))
                continue
            raise
        except urllib.error.URLError:
            time.sleep(3)
    return {}


PARAMS_BASE = {
    "action": "query",
    "format": "json",
    "prop": "imageinfo",
    "iiprop": "url|mime|size|extmetadata",
    "iiurlwidth": "640",
}


def buscar(termino):
    p = dict(PARAMS_BASE, generator="search", gsrnamespace="6", gsrlimit="50", gsrsearch=termino)
    paginas = pedir_json(p).get("query", {}).get("pages", {})
    return sorted(paginas.values(), key=lambda pg: pg.get("index", 9999))


def por_titulo(titulo):
    p = dict(PARAMS_BASE, titles=titulo)
    return list(pedir_json(p).get("query", {}).get("pages", {}).values())


def meta(info, clave):
    return html.unescape(re.sub(r"<[^>]+>", "", info.get("extmetadata", {}).get(clave, {}).get("value", ""))).strip()


def es_valida(pagina, palabras):
    """Foto JPEG, grande, de licencia libre y con el nombre de la especie en el título."""
    info = (pagina.get("imageinfo") or [{}])[0]
    titulo = pagina.get("title", "")
    if info.get("mime") != "image/jpeg" or info.get("width", 0) < 500 or not info.get("thumburl"):
        return False
    if EXCLUIR.search(titulo):
        return False
    # Palabra completa (con plural opcional): "cat" sí coincide con "cats", pero no con "cattle".
    if not any(re.search(r"\b" + re.escape(p) + r"s?\b", titulo, re.IGNORECASE) for p in palabras):
        return False
    return bool(LICENCIA_LIBRE.match(meta(info, "LicenseShortName")))


def elegir(paginas, palabras):
    for pg in paginas:
        if es_valida(pg, palabras):
            return pg
    return None


def descargar(url, destino):
    for intento in range(4):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
            with urllib.request.urlopen(req, timeout=90) as r:
                datos = r.read()
            if len(datos) < 5000:
                return False
            destino.write_bytes(datos)
            return True
        except urllib.error.HTTPError as e:
            if e.code in (429, 503):
                time.sleep(5 * (intento + 1))
                continue
            return False
        except urllib.error.URLError:
            time.sleep(3)
    return False


def main():
    fijas = {}
    if ARCHIVO_FIJAS.exists():
        try:
            fijas = json.loads(ARCHIVO_FIJAS.read_text(encoding="utf-8"))
        except ValueError:
            print("AVISO: tools/fotos_fijas.json no es un JSON válido; se ignora.")

    CARPETA_FOTOS.mkdir(parents=True, exist_ok=True)
    CARPETA_ASSETS.mkdir(parents=True, exist_ok=True)
    creditos, faltan = [], []

    for esp_id, (nombre, busquedas, palabras) in ESPECIES.items():
        elegida = None
        try:
            if esp_id in fijas:
                paginas = por_titulo(fijas[esp_id])
                elegida = paginas[0] if paginas and paginas[0].get("imageinfo") else None
            else:
                for q in busquedas:
                    for filtro in ("incategory:CC-Zero", "incategory:PD-self", ""):
                        termino = f"{q} filetype:bitmap {filtro}".strip()
                        elegida = elegir(buscar(termino), palabras)
                        if elegida:
                            break
                    if elegida:
                        break
        except Exception as e:  # la descarga es opcional: nunca debe romper el build
            print(f"AVISO {esp_id}: error consultando Commons ({e})")

        if elegida:
            info = elegida["imageinfo"][0]
            if descargar(info["thumburl"], CARPETA_FOTOS / f"especie_{esp_id}.jpg"):
                autor = meta(info, "Artist")[:80] or "autor no indicado"
                licencia = meta(info, "LicenseShortName") or "licencia no indicada"
                creditos.append(
                    f"• {nombre}: {elegida['title']} — {autor} — {licencia}\n  {info.get('descriptionurl', '')}"
                )
                print(f"OK    {esp_id}: {elegida['title']} ({licencia})")
                time.sleep(1)
                continue
        faltan.append(esp_id)
        print(f"SIN FOTO {esp_id}: se usará el emoji")
        time.sleep(1)

    (CARPETA_ASSETS / "creditos_fotos.txt").write_text("\n".join(creditos), encoding="utf-8")
    print(f"\nFotos descargadas: {len(creditos)}/{len(ESPECIES)}. Sin foto: {', '.join(faltan) or 'ninguna'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
