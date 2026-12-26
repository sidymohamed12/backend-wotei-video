# 0006 — Accès : visiteur invité sans compte, connexion Google facultative, invitations en phase A, vérification d'âge repoussée

## Statut

proposé (25/12/2026, révisé le 25/12/2026). À VALIDER par Sidy. **Jetons et tickets remplacés par l'ADR 0013.**

**Interprétation à confirmer** : le message de Sidy « pas connexion facultatif » a été compris comme un accès en invité sans compte, avec une connexion facultative. Ce point doit être confirmé. L'e-mail est écarté, puisqu'au Sénégal tout le monde n'en a pas.

## Contexte

Choix déjà faits par Sidy :
- pas de vérification d'âge, de selfie ni d'OCR pour l'instant (préparés plus tard dans le service Python, ADR 0012) ;
- pas de modérateurs ;
- Google évoqué comme moyen de connexion.

Sans compte, il faut pourtant de quoi faire tenir trois choses :
- les **sanctions**, qui doivent viser quelqu'un ;
- les **limites anti-abus** ;
- les **tickets WebSocket**.

## Options

| Option | Avantages | Coûts et risques |
|---|---|---|
| **A. Visiteur invité** : identifiant de visiteur, plus un cookie d'appareil signé côté serveur (`HttpOnly`), plus Turnstile à la création. Google facultatif | Aucune friction, conforme au souhait de Sidy | **Un invité sanctionné revient facilement** : il lui suffit de vider ses cookies ou d'ouvrir une navigation privée |
| B. Google obligatoire | Ancrage plus solide (un compte Google par sanction) | Exclut ceux qui n'ont pas de compte Google. Un compte Google reste facile à créer |
| C. Téléphone avec code SMS obligatoire | Le meilleur ancrage au Sénégal : SIM identifiées, 3 SIM au plus par opérateur selon la presse en 2025 | Coût du SMS, friction, non souhaité pour l'instant |

## Décision proposée

**A**, avec Google facultatif. **C** est prévu comme renforcement en phase B.

- **Création d'un invité** : `POST /api/v1/acces/visiteurs` avec :
  - `{accepteReglesVersion, majeurDeclare: true, genreDeclare?, pays, jetonTurnstile, codeInvitation?}` ;
  - le serveur crée un `visiteur` et un `appareil`, puis pose :
    - le cookie `appareil` : identifiant aléatoire signé HMAC, `HttpOnly; Secure; SameSite=Strict`, valable un an ;
    - le cookie de refresh `HttpOnly` (30 jours, schéma du skill) ;
  - il renvoie un jeton d'accès de 10 minutes, gardé en mémoire.
- **La case « j'ai 18 ans ou plus » ne vérifie rien.** Elle sert seulement à poser la règle et à la faire accepter. Elle est conservée avec sa date et la version des règles.
- **Google facultatif** : `POST /api/v1/acces/google` avec `{idToken, nonce}`. Le front obtient l'`idToken` par Google Identity Services. Le serveur vérifie la signature (clés JWKS de Google), `iss`, `aud`, `exp` et le `nonce`. Il ne conserve que le HMAC du `sub` Google, ni e-mail ni nom. Le visiteur est alors rattaché à ce `sub`, et ses sanctions suivent le `sub` sur tous ses appareils.
- **Phase A, sur invitation** : quand `app.acces.mode=INVITATION`, un `codeInvitation` valide est exigé. Sidy crée ces codes dans la page d'administration : usage unique ou nombre d'usages limité, date d'expiration. Un visiteur invité est réputé « fiable » pour le calcul des sanctions (ADR 0007).
- **Ancrage des sanctions**, dans cet ordre de solidité :
  1. `sub` Google (HMAC) ;
  2. cookie d'appareil ;
  3. identifiant du visiteur.

  **Jamais l'IP** : derrière le CGNAT, des milliers d'abonnés partagent la même. L'IP ne sert qu'au rate-limit, avec des seuils larges.
- **Limites anti-abus sans compte** :
  - Turnstile à la création de chaque invité ;
  - 30 créations d'invité par heure et par IP (seuil large à cause du CGNAT) ;
  - 5 créations par jour et par cookie d'appareil ;
  - tickets WebSocket : 10 par minute et par visiteur ;
  - un visiteur ne compte comme rapporteur fiable qu'après 24 h d'ancienneté (ADR 0007).
- **Tickets WebSocket** : inchangés (ADR 0004). Le principal est le visiteur.

## Conséquences

- Feature `acces` : agrégat `Visiteur`, value objects `AppareilId` et `GoogleSubHash`, ports `VerificateurJetonGooglePort` et `VerificateurTurnstilePort`.
- Révocation selon le skill : `auth:revoked:{jti}` et `auth:valid-after:{visiteurId}`. Une sanction met à jour `valid-after`.
- **Limite connue, à écrire dans les règles et dans le plan** : en phase A, l'âge n'est pas contrôlé du tout, et les sanctions se contournent facilement. C'est acceptable entre adultes connus de Sidy. **Ce ne l'est pas pour une ouverture au public** (porte de phase B, voir le plan).
- Variables : `GOOGLE_CLIENT_ID`, `TURNSTILE_SITE_KEY`, `TURNSTILE_SECRET`, `APPAREIL_COOKIE_SECRET`, `ACCES_MODE`.

## Sources

- Turnstile, offre gratuite (20 widgets, 10 noms d'hôte par widget) : https://developers.cloudflare.com/turnstile/plans/ (officiel, consulté le 25/12/2026).
- Identification obligatoire des SIM : https://www.osiris.sn/identification-des-cartes-sim-l-artp-fixe-la-date-limite-au-31-mars-2025.html (presse, 2025).
- Vérification de l'ID token Google côté serveur (Google Identity Services) : https://developers.google.com/identity/gsi/web/guides/verify-google-id-token (officiel, **page non rouverte le 25/12/2026**).
