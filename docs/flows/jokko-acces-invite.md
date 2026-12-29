# Flux : accès invité

Construit selon les ADR [0006](../adr/0006-acces-invite-google-facultatif.md) et [0013](../adr/0013-visiteur-par-cookie-signe.md). La connexion Google prévue au départ n'a pas été construite.

```mermaid
sequenceDiagram
    autonumber
    participant U as Navigateur
    participant TS as Cloudflare Turnstile
    participant API as API REST
    participant AC as acces
    participant PG as PostgreSQL

    U->>API: GET /api/v1/acces
    API-->>U: version des règles, pays déduit de l'adresse IP, code d'invitation exigé ou non + cookie XSRF-TOKEN
    U->>U: règles à accepter, case "j'ai 18 ans ou plus"
    U->>TS: défi, seulement pour un nouveau visiteur
    TS-->>U: jetonTurnstile
    U->>API: POST /api/v1/acces/visiteurs {reglesVersion, majeurDeclare, jetonTurnstile, codeInvitation?}
    API->>AC: EntrerUseCase
    AC->>AC: majorité déclarée, règles à jour, pays ouvert
    alt nouveau visiteur
        AC->>AC: code d'invitation accepté
        AC->>TS: siteverify(jetonTurnstile)
        AC->>PG: une utilisation de moins pour l'invitation
    end
    AC->>PG: visiteur enregistré, son identifiant est gardé s'il est déjà connu
    API-->>U: 204 + Set-Cookie visiteur (signé, 1 an, HttpOnly, Secure, SameSite=Strict)
```

L'invitation n'est comptée qu'après l'anti-robot : une vérification ratée ne l'use pas.

| Cas | Réponse |
|---|---|
| Anti-robot refusé | `403 VERIFICATION_REFUSEE` |
| Invitation invalide, épuisée ou expirée | `403 INVITATION_INVALIDE` |
| Case 18 ans non cochée | `422 MAJORITE_REQUISE` |
| Règles changées depuis l'affichage | `422 REGLES_PERIMEES` |
| Pays fermé (tous sont ouverts depuis l'ADR 0015) | `422 PAYS_FERME` |
| Trop de requêtes | `429` + `Retry-After` |
