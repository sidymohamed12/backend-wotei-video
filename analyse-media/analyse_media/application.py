"""API interne, jamais exposée à Internet (ADR 0012)."""

import asyncio
import hmac
import os
import time
from typing import Protocol

from fastapi import FastAPI, Header, HTTPException, Request

from analyse_media.modele import NOM, VERSION, ImageRefusee, Modele

TAILLE_MAX = 100 * 1024
# L'application n'attend pas la réponse plus de 2 s (app.images.delai-appel).
REPONSE_MAX_S = 1.7
# Avant la première image, puis moyenne glissante des calculs.
DUREE_INITIALE_S = 0.1
POIDS_DERNIERE = 0.2


class Noteur(Protocol):
    def noter(self, jpeg: bytes) -> float: ...


def creer(noteur: Noteur, jeton: str, image: str = "") -> FastAPI:
    if not jeton:
        raise ValueError("ANALYSE_MEDIA_TOKEN est obligatoire")
    api = FastAPI(title="analyse-media", docs_url=None, redoc_url=None, openapi_url=None)
    calcul = asyncio.Lock()
    en_attente = 0
    duree = DUREE_INITIALE_S

    @api.get("/health/liveness")
    @api.get("/health/readiness")
    async def sante() -> dict[str, str]:
        return {"status": "UP", "image": image}

    @api.post("/v1/images/analyses")
    async def analyser(requete: Request, x_service_token: str = Header(default="")) -> dict:
        nonlocal en_attente, duree
        arrivee = time.perf_counter()
        if not hmac.compare_digest(x_service_token.encode(), jeton.encode()):
            raise HTTPException(401, "jeton refusé")
        if requete.headers.get("content-type") != "image/jpeg":
            raise HTTPException(415, "JPEG seulement")
        image = await _lire(requete)
        # Mieux vaut refuser vite : au-delà, la réponse arriverait après le délai de l'appelant.
        if en_attente and en_attente + 1 > REPONSE_MAX_S / duree:
            raise HTTPException(503, "service surchargé")
        en_attente += 1
        try:
            async with calcul:
                debut = time.perf_counter()
                # Plus personne n'attend cette réponse : la calculer retarderait les suivantes.
                if debut - arrivee + duree > REPONSE_MAX_S:
                    # Un calcul très lent, une fois, ne doit pas faire tout refuser pour toujours.
                    duree *= 1 - POIDS_DERNIERE
                    raise HTTPException(503, "service surchargé")
                nudite = await asyncio.to_thread(noteur.noter, image)
                duree += POIDS_DERNIERE * (time.perf_counter() - debut - duree)
        except ImageRefusee as erreur:
            raise HTTPException(422, "image illisible") from erreur
        finally:
            en_attente -= 1
        return {
            "modele": NOM,
            "version": VERSION,
            "scores": {"nudite": round(nudite, 4)},
            "dureeMs": round((time.perf_counter() - debut) * 1000),
        }

    return api


async def _lire(requete: Request) -> bytes:
    image = bytearray()
    async for morceau in requete.stream():
        image += morceau
        if len(image) > TAILLE_MAX:
            raise HTTPException(413, "image trop lourde")
    return bytes(image)


def demarrer() -> FastAPI:
    # Deux fils coûteraient plus de processeur par image, repris à l'application (docs/test-de-charge.md).
    modele = Modele(os.environ["ANALYSE_MEDIA_MODELE"], int(os.environ.get("ANALYSE_MEDIA_FILS", "1")))
    jeton = os.environ.get("ANALYSE_MEDIA_TOKEN", "")
    return creer(modele, jeton, os.environ.get("ANALYSE_MEDIA_VERSION", ""))
