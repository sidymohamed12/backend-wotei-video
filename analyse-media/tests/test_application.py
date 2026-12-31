import ast
import io
import os
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from types import SimpleNamespace

import numpy as np
import onnxruntime as ort
import pytest
from fastapi.testclient import TestClient
from PIL import Image

from analyse_media.application import DUREE_INITIALE_S, REPONSE_MAX_S, TAILLE_MAX, creer
from analyse_media.modele import Modele

JETON = "jeton-de-test"
CHEMIN = "/v1/images/analyses"
PARTIES_NUDENET = [
    "FEMALE_GENITALIA_COVERED", "FACE_FEMALE", "BUTTOCKS_EXPOSED", "FEMALE_BREAST_EXPOSED",
    "FEMALE_GENITALIA_EXPOSED", "MALE_BREAST_EXPOSED", "ANUS_EXPOSED", "FEET_EXPOSED", "BELLY_COVERED",
    "FEET_COVERED", "ARMPITS_COVERED", "ARMPITS_EXPOSED", "FACE_MALE", "BELLY_EXPOSED",
    "MALE_GENITALIA_EXPOSED", "ANUS_COVERED", "FEMALE_BREAST_COVERED", "BUTTOCKS_COVERED",
]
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
    reponse = client.post(CHEMIN, content=jpeg(couleur=couleur), headers=ENTETES)

    assert reponse.status_code == 200
    assert reponse.json()["scores"]["nudite"] < 0.1
    assert reponse.json()["modele"] == "NudeNet-320n"


@pytest.mark.parametrize(
    ("notes", "attendue"),
    [
        ({"FEMALE_GENITALIA_EXPOSED": 0.7}, 0.7),
        ({"MALE_GENITALIA_EXPOSED": 0.8}, 0.8),
        ({"FEMALE_GENITALIA_COVERED": 0.6, "FEMALE_GENITALIA_EXPOSED": 0.4}, 0),
        ({"FEMALE_BREAST_EXPOSED": 0.9}, 0),
        ({"MALE_BREAST_EXPOSED": 0.9}, 0),
        ({"BUTTOCKS_EXPOSED": 0.9}, 0),
        ({"ANUS_EXPOSED": 0.9}, 0),
        ({}, 0),
    ],
)
def test_seul_un_sexe_visible_compte(monkeypatch, notes, attendue):
    # Une zone vide, puis une zone avec les notes de l'essai.
    sortie = np.zeros((1, 22, 2), dtype=np.float32)
    for partie, note in notes.items():
        sortie[0, 4 + PARTIES_NUDENET.index(partie), 1] = note

    class Session:
        def __init__(self, *_, **__): ...

        def get_inputs(self):
            return [SimpleNamespace(name="images")]

        def run(self, *_):
            return [sortie]

    monkeypatch.setattr("analyse_media.modele.ort.InferenceSession", Session)

    assert Modele("modele.onnx", 1).noter(jpeg()) == pytest.approx(attendue)


def test_le_modele_range_les_parties_du_corps_dans_l_ordre_attendu():
    """Un autre fichier NudeNet, avec un autre ordre, ferait bannir pour un visage."""
    session = ort.InferenceSession(os.environ["ANALYSE_MEDIA_MODELE"], providers=["CPUExecutionProvider"])
    noms = ast.literal_eval(session.get_modelmeta().custom_metadata_map["names"])

    assert [noms[rang] for rang in range(len(noms))] == PARTIES_NUDENET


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
    assert client.get("/health/readiness").json() == {"status": "UP", "image": ""}


def test_la_sante_dit_quelle_image_tourne():
    noteur = SimpleNamespace(noter=lambda jpeg: 0.0)
    with TestClient(creer(noteur, JETON, "registre/analyse@sha256:abc")) as client:
        assert client.get("/health/readiness").json()["image"] == "registre/analyse@sha256:abc"


def test_refuse_de_demarrer_sans_jeton():
    with pytest.raises(ValueError, match="ANALYSE_MEDIA_TOKEN"):
        creer(None, "")


def test_refuse_vite_quand_il_est_surcharge():
    suite = threading.Event()
    places = int(REPONSE_MAX_S / DUREE_INITIALE_S)

    class Bloque:
        def noter(self, _):
            suite.wait(10)
            return 0.0

    with TestClient(creer(Bloque(), JETON)) as client, ThreadPoolExecutor(places + 1) as envois:
        reponses = [envois.submit(client.post, CHEMIN, content=b"x", headers=ENTETES)
                    for _ in range(places + 1)]
        premier = next(as_completed(reponses, timeout=10))
        assert premier.result().status_code == 503
        suite.set()
        assert sorted(r.result().status_code for r in reponses) == [200] * places + [503]


def test_ne_calcule_pas_une_image_que_personne_n_attend_plus(monkeypatch):
    monkeypatch.setattr("analyse_media.application.REPONSE_MAX_S", 0.5)
    calculs = []

    class Lent:
        def noter(self, _):
            calculs.append(1)
            time.sleep(0.3)
            return 0.0

    with TestClient(creer(Lent(), JETON)) as client, ThreadPoolExecutor(4) as envois:
        codes = [r.status_code for r in envois.map(
            lambda _: client.post(CHEMIN, content=b"x", headers=ENTETES), range(4))]

    assert codes.count(200) == len(calculs)
    assert 503 in codes


def test_recommence_a_repondre_apres_un_calcul_tres_lent(monkeypatch):
    monkeypatch.setattr("analyse_media.application.REPONSE_MAX_S", 0.2)
    durees = [1.5]

    class LentUneFois:
        def noter(self, _):
            time.sleep(durees.pop() if durees else 0)
            return 0.0

    with TestClient(creer(LentUneFois(), JETON)) as client:
        codes = [client.post(CHEMIN, content=b"x", headers=ENTETES).status_code for _ in range(20)]

    assert codes[0] == 200
    assert codes[1] == 503
    assert codes[-1] == 200
