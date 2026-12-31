# Déploiement automatique

Chaque fusion dans `preprod` met en ligne toute seule, dans le dépôt de l'API comme dans celui du site. Raisons de ce choix : [ADR 0019](adr/0019-deploiement-automatique.md).

```mermaid
flowchart LR
  F[Fusion dans preprod] --> T[Tests sur GitHub]
  T --> I[Images privées sur ghcr.io]
  I -->|le serveur regarde chaque minute| S[Serveur]
  S -->|ok ou echec| G[Résultat sur GitHub]
  I -->|il regarde aussi chaque minute| S2[Second serveur : analyse d'image]
```

## Installer, une seule fois

JOKKO doit déjà tourner sur le serveur ([guide](deploiement-gratuit.md)).

1. Créer un jeton GitHub : <https://github.com/settings/tokens/new?scopes=read:packages&description=jokko-serveur>. Cocher **seulement** `read:packages`, choisir une durée, puis copier le jeton. Noter sa date de fin.
2. Depuis ce dossier, lancer la commande et coller le jeton quand elle le demande :

```bash
./outils/installer-deploiement.sh ubuntu@ADRESSE_IP ~/.ssh/jokko
```

Avec un [second serveur](second-serveur.md), ajouter son adresse. Il reçoit le même jeton et se met ensuite à jour seul :

```bash
./outils/installer-deploiement.sh ubuntu@ADRESSE_IP ~/.ssh/jokko ubuntu@ADRESSE_DU_SECOND
```

Le jeton va directement sur les serveurs. Il ne passe ni par Git, ni par GitHub Actions.

À relancer quand le jeton expire. Sans rien coller, le jeton déjà en place est gardé. Les scripts `mise-a-jour.sh`, `sante.sh` et `mise-a-jour-analyse.sh` arrivent avec chaque version et se remplacent seuls ; relancer la commande seulement si les minuteries écrites dans `installer-deploiement.sh` changent. La même commande installe le contrôle du serveur, lu par la [surveillance](surveillance.md).

## Suivre une mise en ligne

Dans l'onglet **Actions** du dépôt : vert, la version est en ligne ; rouge, l'ancienne version tourne toujours. GitHub prévient aussi par e-mail.

Les journaux sont sur le serveur :

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo journalctl -u jokko-mise-a-jour --since "1 hour ago" --no-pager'
```

| Problème | Cause probable |
|---|---|
| « L'ancienne a été remise » | la nouvelle version ne démarre pas : lire les journaux |
| « Le serveur n'a pas répondu à temps » | serveur éteint, script pas installé ou jeton expiré |
| `denied` ou `unauthorized` dans les journaux | jeton expiré : relancer l'installation |

Une version qui a échoué n'est pas réessayée. Pour la relancer : **Actions > Re-run all jobs**, et non « Re-run failed jobs ».

## Revenir en arrière

Annuler la fusion sur GitHub (**Revert**), puis fusionner cette annulation dans `preprod`. La base ne revient pas en arrière : les 5 dernières copies sont dans `jokko/sauvegardes`.

## Changer un réglage

Les mots de passe et les clés restent dans `.env.serveur`, hors de Git. Pour en changer un, le modifier puis relancer `outils/serveur-gratuit.sh`, en se plaçant sur `preprod` à jour dans les deux dossiers. Sinon, le script refuse de partir. **Une version qui demande une nouvelle variable obligatoire ne démarrera pas** tant que cette variable n'est pas sur le serveur.

## Suspendre

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo systemctl disable --now jokko-mise-a-jour.timer'
```
