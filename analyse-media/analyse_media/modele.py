"""Lit une image JPEG et rend sa note de nudité. Rien n'est écrit sur disque ni dans les journaux."""

import io

import numpy as np
import onnxruntime as ort
from PIL import Image

NOM = "Marqo/nsfw-image-detection-384"
VERSION = "0c26ec2"
COTE = 384
COTE_MAX = 1920
INDICE_NUDITE = 0


class ImageRefusee(Exception):
    """L'image n'est pas un JPEG lisible, ou elle est trop grande."""


class Modele:
    def __init__(self, chemin: str, fils: int):
        options = ort.SessionOptions()
        options.intra_op_num_threads = fils
        self._session = ort.InferenceSession(chemin, options, providers=["CPUExecutionProvider"])

    def noter(self, jpeg: bytes) -> float:
        """Entre 0 (rien) et 1 (nudité certaine)."""
        (logits,) = self._session.run(None, {"pixel_values": _preparer(jpeg)})
        exposants = np.exp(logits[0] - logits[0].max())
        return float(exposants[INDICE_NUDITE] / exposants.sum())


def _preparer(jpeg: bytes) -> np.ndarray:
    try:
        with Image.open(io.BytesIO(jpeg), formats=["JPEG"]) as image:
            # Les dimensions sont lues avant les pixels : une petite image peut en cacher une énorme.
            if max(image.size) > COTE_MAX:
                raise ImageRefusee
            pixels = image.convert("RGB").resize((COTE, COTE), Image.Resampling.BICUBIC)
    except (OSError, SyntaxError, ValueError) as erreur:
        raise ImageRefusee from erreur
    normalise = (np.asarray(pixels, dtype=np.float32) / 255 - 0.5) / 0.5
    return normalise.transpose(2, 0, 1)[np.newaxis]
