import io

import pytest
from PIL import Image

from mesure import intervalle, lire, preparer, resumer


def ligne(visible, peau="foncee", lumiere="faible"):
    return {"fichier": "x.jpg", "sexe_visible": visible, "peau": peau, "lumiere": lumiere}


def test_compte_les_oublis_et_les_fausses_alertes_par_groupe():
    claire = ligne("non", peau="claire")
    notes = [(ligne("oui"), 0.9), (ligne("oui"), 0.2), (claire, 0.3), (ligne("non"), 0.0)]

    textes = resumer(notes)

    # À 0,25 : un sexe visible sur deux est manqué, une image sans sexe sur deux est prise pour un sexe.
    seuil = next(texte for texte in textes if texte.startswith("  0.25 "))
    assert seuil.count("50.0%") == 2
    assert "\npeau foncee : 2 avec sexe visible, 1 sans" in textes
    assert "\nlumière faible : 2 avec sexe visible, 2 sans" in textes


def test_peu_d_images_donnent_un_taux_incertain():
    bas, haut = intervalle(0, 10)
    assert bas == pytest.approx(0, abs=1e-9)
    assert 0.25 < haut < 0.3
    assert any("trop incertains" in texte for texte in resumer([(ligne("oui"), 0.9)]))


def test_prepare_l_image_comme_le_navigateur(tmp_path):
    Image.new("RGB", (1280, 720), "white").save(tmp_path / "x.png")
    with Image.open(io.BytesIO(preparer(tmp_path / "x.png", 0.5))) as image:
        assert (image.format, image.size) == ("JPEG", (640, 360))
        assert image.getpixel((5, 5))[0] == pytest.approx(128, abs=3)


def test_refuse_une_ligne_mal_remplie(tmp_path):
    (tmp_path / "images.csv").write_text("fichier,sexe_visible,peau,lumiere\nx.jpg,peut-etre,claire,bonne\n")
    with pytest.raises(SystemExit, match="ligne 2"):
        lire(tmp_path)
