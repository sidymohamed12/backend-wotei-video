# 0001 — Monolithe modulaire Spring Boot, PWA Angular et un service Python interne d'analyse d'images

## Statut

accepté (29/12/2026, une fois en ligne). Écarts : le stockage objet n'a pas été construit, les preuves sont en base ; l'administration est une application à part ([ADR 0018](0018-administration-en-local-seulement.md)).

## Contexte

Le projet est un vidéo-chat aléatoire au format OmeTV, pour le Sénégal. Il est développé par une seule personne et vise au plus 900 utilisateurs par jour. Les conventions de Sidy sont Spring Boot (`spring-boot-sidy`) et Angular (`angular-sidy`). Sidy souhaite un **service Python à part** pour l'analyse d'images, et plus tard pour l'âge et l'OCR (voir l'ADR 0012). Le flux vidéo ne passe pas par l'application : elle ne fait que la signalisation, l'appariement, le chat texte, les signalements et les sanctions.

## Options

| Option | Avantages | Coûts |
|---|---|---|
| **A. Monolithe modulaire Spring Boot (3 features : `acces`, `rencontre`, `moderation`) + service Python interne `analyse-media`** | Un seul déploiement métier, conforme au skill. Le calcul lourd est isolé dans un conteneur séparé. Le Python est prêt pour l'âge et l'OCR | Deux langages. Le Python n'est couvert par aucun skill de Sidy, il lui faut des conventions minimales (ADR 0012) |
| B. Monolithe seul, inférence en Java (ONNX Runtime) | Une seule pile | Écosystème de modèles moins riche. À refaire quand l'âge et l'OCR arriveront en Python |
| C. Microservices | — | Sans objet à 900 utilisateurs par jour pour un développeur seul |

## Décision

**A.** Trois features, plus `shared` :
- `acces` : visiteurs invités, invitations de la phase A, connexion Google facultative, appareil, effacement ;
- `rencontre` : file d'attente, appariement, signalisation, chat texte, blocages, serveurs ICE ;
- `moderation` : échantillons, signalements, preuves, sanctions automatiques, contestations, alertes graves, page d'administration.

Les sanctions sont rangées dans `moderation` : une feature séparée n'apporterait rien à ce volume.

La passerelle WebSocket est transverse (`shared/infrastructure/websocket`, port `NotificationTempsReelPort`). Le service `analyse-media` est joint par le port `ClassifieurImagePort` de `moderation`, sur le réseau Docker interne seulement.

## Conséquences

- Les règles de `spring-boot-sidy` s'appliquent sans exception : `domain` en JDK pur, pas d'import entre features, un use case par classe.
- Ni Kubernetes ni broker. Docker Compose sur un VPS (ADR 0009).
- **La logique WebRTC côté client** (négociation, ICE restart, `getStats`) s'écrit en TypeScript natif. Il faut un vrai savoir-faire WebRTC, au-delà d'Angular.
- **Aucun agent de la chaîne n'est dédié à Python.** Le service `analyse-media` est confié à `backend-dev` avec les conventions de l'ADR 0012. À confirmer par Sidy.

## Sources

- Spring Boot 4.2.1 : https://spring.io/projects/spring-boot (consulté le 25/12/2026, officiel).
- Angular 22, LTS jusqu'en juin 2028 : https://angular.dev/reference/releases (consulté le 25/12/2026, officiel).
