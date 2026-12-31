"""Mesure les oublis et les fausses alertes du modèle sur un dossier d'images (docs/mesure-nudite.md).

Rien n'est écrit sur disque, et aucun nom de fichier n'est affiché : seulement des totaux.
"""

import csv
import io
import math
import os
import sys
from collections import defaultdict
from pathlib import Path

from PIL import Image, ImageEnhance

from analyse_media.modele import Modele

SEUILS = (0.1, 0.15, 0.2, 0.25, 0.3, 0.4, 0.5, 0.6, 0.7)
# Comme le navigateur (frontend, capture-image.ts).
COTE_MAX = 640
QUALITE = 70
# Sous ce nombre d'images, un taux ne permet pas de choisir un seuil.
MINIMUM = 100


def lire(dossier: Path) -> list[dict[str, str]]:
    with open(dossier / "images.csv", encoding="utf-8-sig", newline="") as fichier:
        lignes = list(csv.DictReader(fichier))
    for numero, ligne in enumerate(lignes, start=2):
        if ligne.get("sexe_visible") not in ("oui", "non") or not all(
            ligne.get(nom) for nom in ("fichier", "peau", "lumiere")
        ):
            attendu = "fichier, sexe_visible (oui ou non), peau, lumiere"
            raise SystemExit(f"images.csv, ligne {numero} : {attendu}")
    return lignes


def preparer(chemin: Path, luminosite: float) -> bytes:
    with Image.open(chemin) as image:
        image = image.convert("RGB")
        image.thumbnail((COTE_MAX, COTE_MAX))
        sortie = io.BytesIO()
        ImageEnhance.Brightness(image).enhance(luminosite).save(sortie, "JPEG", quality=QUALITE)
    return sortie.getvalue()


def intervalle(touchees: int, total: int) -> tuple[float, float]:
    """Où se trouve le vrai taux, 19 fois sur 20 (intervalle de Wilson)."""
    z = 1.96
    p = touchees / total
    centre = p + z * z / (2 * total)
    marge = z * math.sqrt(p * (1 - p) / total + z * z / (4 * total * total))
    return (centre - marge) / (1 + z * z / total), (centre + marge) / (1 + z * z / total)


def resumer(notes: list[tuple[dict[str, str], float]]) -> list[str]:
    """Un tableau par groupe : sexes visibles manqués, et autres images prises pour un sexe."""
    groupes = defaultdict(list)
    for ligne, note in notes:
        for groupe in ("toutes", f"peau {ligne['peau']}", f"lumière {ligne['lumiere']}"):
            groupes[groupe].append((ligne["sexe_visible"] == "oui", note))
    textes = []
    for groupe, valeurs in groupes.items():
        positifs = [note for visible, note in valeurs if visible]
        negatifs = [note for visible, note in valeurs if not visible]
        textes.append(f"\n{groupe} : {len(positifs)} avec sexe visible, {len(negatifs)} sans")
        if min(len(positifs), len(negatifs)) < MINIMUM:
            textes.append(f"  moins de {MINIMUM} images d'un côté : taux trop incertains")
        textes.append("  seuil   oublis                fausses alertes")
        for seuil in SEUILS:
            oublis = _taux(sum(note < seuil for note in positifs), len(positifs))
            alertes = _taux(sum(note >= seuil for note in negatifs), len(negatifs))
            textes.append(f"  {seuil:<5}   {oublis:<20}  {alertes}")
    return textes


def _taux(touchees: int, total: int) -> str:
    if not total:
        return "-"
    bas, haut = intervalle(touchees, total)
    return f"{touchees / total:.1%} ({bas:.0%} à {haut:.0%})"


def principal() -> None:
    dossier = Path(sys.argv[1])
    luminosite = float(sys.argv[2]) if len(sys.argv) > 2 else 1.0
    modele = Modele(os.environ["ANALYSE_MEDIA_MODELE"], os.cpu_count() or 1)
    notes = [
        (ligne, modele.noter(preparer(dossier / ligne["fichier"], luminosite))) for ligne in lire(dossier)
    ]
    print(f"{len(notes)} images, luminosité x {luminosite}")
    print("\n".join(resumer(notes)))


if __name__ == "__main__":
    principal()
