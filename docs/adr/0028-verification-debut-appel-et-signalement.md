# 0028. Vérifier les images au début de l'appel, puis seulement après un signalement

Statut : proposé (29/12/2026, demandé par Sidy), à accepter une fois essayé. Remplace, dans l'ADR 0007, la vérification toutes les 10 s pendant tout l'appel. Complète les ADR 0008, 0012, 0016 et 0020.

## Contexte

Le site envoyait une image toutes les 3 s, puis toutes les 10 s jusqu'à la fin de l'appel. L'analyse est ce qui épuise le serveur en premier ([test de charge](../test-de-charge.md)), et un appel long coûtait sans arrêt.

## Options

| Option | Limite |
|---|---|
| Garder une image toutes les 10 s | le serveur sature, la protection baisse pour tout le monde |
| Vérifier le début seulement | rien ne confirme un signalement fait plus tard |
| **Début, puis captures envoyées au signalement** | la nudité montrée plus tard dépend d'un signalement |
| Ajouter un contrôle au hasard en milieu d'appel | plus de charge ; peut-être plus tard |

## Décision

1. **Début d'appel** : image floue, une vérification toutes les 3 s, jusqu'à 3 images `SURE` de suite. Une image douteuse remet le compte à zéro. Une absence de réponse n'y change rien : elle ne compte pas comme une image sûre, mais repartir de zéro ferait envoyer encore plus d'images à un serveur déjà débordé. `NUDITE` coupe l'appel et signale, comme avant. Tout recommence quand l'autre personne rallume sa caméra.
2. **Ensuite, plus rien ne part.** Le navigateur garde une capture toutes les 10 s, 5 au plus, en mémoire seulement.
3. **« Signaler »** ajoute une dernière capture, 6 au plus en tout, et floute l'image. Annuler remet tout comme avant.
4. **Motif `NUDITE`** : le signalement est enregistré et l'appel coupé tout de suite. Les captures partent ensuite, une par une, la plus récente d'abord. La personne ne les voit pas et n'en choisit aucune.
5. **Autre motif, « Suivant » ou fin d'appel** : les captures sont effacées, rien n'est envoyé. Quand c'est l'autre qui part, elles restent jusqu'à la recherche suivante (2,5 s, ou le temps que la fenêtre de signalement est ouverte).

## Côté API : aucune nouvelle route

- Les captures passent par `POST /api/v1/rencontres/{id}/images`, avec les mêmes contrôles : participant à cet appel, fini depuis moins de 10 min, 30 images par minute et par personne, 100 Ko, WAF.
- **Une note d'au moins 0,6 s'ajoute au signalement `NUDITE` déjà fait par la même personne pour le même appel.** La plus haute est gardée, puis la règle des 2 personnes fiables est vérifiée (ADR 0007). Il reste un seul signalement, jamais deux.
- Sous 0,6, ou si l'analyse échoue ou déborde : aucune note n'est écrite, c'est un signalement normal (3 en 24 h, ADR 0016).
- Un signalement pour un autre motif ne reçoit jamais de note.
- **Une capture vient du navigateur, elle peut être fabriquée.** Elle ne pèse pas plus que l'image du début : il faut 2 personnes fiables différentes, et la fiabilité reste celle du moment du signalement.
- L'image n'est écrite nulle part : ni en base, ni sur disque, ni dans les journaux.

## Limites acceptées

- **Une nudité montrée après le début de l'appel n'est plus floutée ni coupée automatiquement.** Il faut que l'autre personne signale. Quelqu'un qui connaît la règle peut attendre une dizaine de secondes.
- Une capture toutes les 10 s peut manquer un geste bref. Celle prise au clic sur « Signaler » aide seulement si la nudité est encore visible.
- Fermer l'onglet juste après avoir signalé peut perdre les captures. Le signalement, lui, est enregistré.
- Les captures comptent dans les 30 images par minute : après plusieurs appels très courts, certaines peuvent être refusées.

## Conséquences

- L'ancien site marche avec la nouvelle API, et le nouveau site avec l'ancienne : seules les notes des captures sont alors ignorées.
- Les conditions changent : `app.acces.regles-version` passe au 30/12/2026, chacun les accepte à nouveau.
- Dans l'administration et sur Telegram, « vue par l'analyse d'image » ne veut plus dire que personne n'a signalé à la main.
