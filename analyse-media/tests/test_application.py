import io
import os
import threading
from concurrent.futures import ThreadPoolExecutor, as_completed

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from analyse_media.application import ATTENTE_MAX, TAILLE_MAX, creer
from analyse_media.modele import Modele

JETON = "jeton-de-test"
CHEMIN = "/v1/images/analyses"
ENTETES = {"X-Service-Token": JETON, "Content-Type": "image/jpeg"}


def jpeg(taille=(320, 240), couleur="#5a3825") -> bytes:
    sortie = io.BytesIO()
    Image.new("RGB", taille, couleur).save(sortie, "JPEG")
    return sortie.getvalue()


@pytest.fixture(scope="module")
def client():
    with TestClient(creer(Modele(os.environ["ANALYSE_MEDIA_MODELE"], 2), JETON)) as client:
        yield client


@pytest.mark.parametrize("couleur", ["black", "white", "#5a3825", "#c68642"])
def test_une_image_vide_n_accuse_personne(client, couleur):
    """Le modèle hésite sur une image unie (0,2 à 0,4). Des étiquettes inversées dépasseraient 0,6."""
    reponse = client.post(CHEMIN, content=jpeg(couleur=couleur), headers=ENTETES)

    assert reponse.status_code == 200
    assert reponse.json()["scores"]["nudite"] < 0.5
    assert reponse.json()["modele"] == "Marqo/nsfw-image-detection-384"


def test_refuse_sans_le_bon_jeton(client):
    assert client.post(CHEMIN, content=jpeg(), headers={"Content-Type": "image/jpeg"}).status_code == 401
    faux = ENTETES | {"X-Service-Token": "faux"}
    assert client.post(CHEMIN, content=jpeg(), headers=faux).status_code == 401


def test_refuse_ce_qui_n_est_pas_un_jpeg(client):
    png = io.BytesIO()
    Image.new("RGB", (10, 10)).save(png, "PNG")

    autre_type = ENTETES | {"Content-Type": "image/png"}
    assert client.post(CHEMIN, content=png.getvalue(), headers=autre_type).status_code == 415
    for contenu in (b"", b"texte", png.getvalue(), jpeg()[:200]):
        assert client.post(CHEMIN, content=contenu, headers=ENTETES).status_code == 422


def test_refuse_une_image_trop_lourde_ou_trop_grande(client):
    assert client.post(CHEMIN, content=b"x" * (TAILLE_MAX + 1), headers=ENTETES).status_code == 413
    assert client.post(CHEMIN, content=jpeg((2000, 10)), headers=ENTETES).status_code == 422


def test_dit_qu_il_est_pret(client):
    assert client.get("/health/readiness").json() == {"status": "UP"}


def test_refuse_de_demarrer_sans_jeton():
    with pytest.raises(ValueError, match="ANALYSE_MEDIA_TOKEN"):
        creer(None, "")


def test_refuse_vite_quand_il_est_surcharge():
    suite = threading.Event()

    class Lent:
        def noter(self, _):
            suite.wait(10)
            return 0.0

    with TestClient(creer(Lent(), JETON)) as client, ThreadPoolExecutor(ATTENTE_MAX + 1) as envois:
        reponses = [envois.submit(client.post, CHEMIN, content=b"x", headers=ENTETES)
                    for _ in range(ATTENTE_MAX + 1)]
        premier = next(as_completed(reponses, timeout=10))
        assert premier.result().status_code == 503
        suite.set()
        assert sorted(r.result().status_code for r in reponses) == [200] * ATTENTE_MAX + [503]
