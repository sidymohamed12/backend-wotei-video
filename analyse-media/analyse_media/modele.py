"""Cherche un sexe visible dans une image JPEG. Rien n'est écrit sur disque ni dans les journaux."""

import io

import numpy as np
import onnxruntime as ort
from PIL import Image

NOM = "NudeNet-320n"
VERSION = "3.4.2"
COTE = 320
COTE_MAX = 1920
# Chaque zone trouvée a 4 coordonnées, puis une note pour chacune des 18 parties du corps, dans cet ordre.
COORDONNEES = 4
PARTIES = 18
SEXE_FEMME = 4
SEXE_HOMME = 14

# Sans cela, ONNX Runtime prépare des statistiques d'usage pour Microsoft.
ort.disable_telemetry_events()


class ImageRefusee(Exception):
    """L'image n'est pas un JPEG lisible, ou elle est trop grande."""


class Modele:
    def __init__(self, chemin: str, fils: int):
        options = ort.SessionOptions()
        options.intra_op_num_threads = fils
        self._session = ort.InferenceSession(chemin, options, providers=["CPUExecutionProvider"])
        self._entree = self._session.get_inputs()[0].name

    def noter(self, jpeg: bytes) -> float:
        """De 0 à 1 : la note du pénis ou du vagin le plus visible. Le reste du corps vaut 0."""
        zones = self._session.run(None, {self._entree: _preparer(jpeg)})[0][0]
        parties = zones[COORDONNEES : COORDONNEES + PARTIES]
        # Une zone est ce que sa meilleure note dit : un sexe couvert ou un ventre n'est pas un sexe visible.
        est_un_sexe = np.isin(parties.argmax(axis=0), (SEXE_FEMME, SEXE_HOMME))
        return float(parties.max(axis=0)[est_un_sexe].max(initial=0.0))


def _preparer(jpeg: bytes) -> np.ndarray:
    try:
        with Image.open(io.BytesIO(jpeg), formats=["JPEG"]) as image:
            # Les dimensions sont lues avant les pixels : une petite image peut en cacher une énorme.
            if max(image.size) > COTE_MAX:
                raise ImageRefusee
            # Complétée en carré noir, pour ne pas déformer le corps.
            carre = Image.new("RGB", (max(image.size),) * 2)
            carre.paste(image.convert("RGB"))
    except (OSError, SyntaxError, ValueError) as erreur:
        raise ImageRefusee from erreur
    pixels = np.asarray(carre.resize((COTE, COTE), Image.Resampling.BILINEAR), dtype=np.float32) / 255
    return pixels.transpose(2, 0, 1)[np.newaxis]
