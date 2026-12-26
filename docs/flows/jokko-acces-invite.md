# Flux prévu : accès invité, invitation de la phase A et connexion Google facultative

Ce flux est **à construire** (ADR 0006). Le parcours invité est une **interprétation à confirmer** par Sidy.

## 1. Arrivée d'un invité

```mermaid
sequenceDiagram
    autonumber
    participant U as Navigateur
    participant TS as Cloudflare Turnstile
    participant API as API REST
    participant AC as acces
    participant PG as PostgreSQL

    U->>U: écran d'accueil : règles, case "j'ai 18 ans ou plus", pays déduit de l'adresse IP, "Je suis" (facultatif)
    U->>TS: défi invisible
    TS-->>U: jetonTurnstile
    U->>API: POST /api/v1/acces/visiteurs (Idempotency-Key) {accepteReglesVersion, majeurDeclare, genreDeclare?, jetonTurnstile, codeInvitation?}
    API->>AC: CreerVisiteurUseCase (30 par heure et par IP, 5 par jour et par appareil)
    AC->>TS: siteverify(jetonTurnstile)
    alt mode INVITATION (phase A)
        AC->>PG: UPDATE invitation SET utilisations = utilisations + 1 WHERE code_hmac = ? AND utilisations < max AND expire_le > now()
        Note over AC: 0 ligne → 403 "invitation invalide"
    end
    AC->>AC: cookie appareil présent et valide ? sinon nouvel appareil
    AC->>AC: SanctionActivePort(appareil) → 403 si sanction en cours
    AC->>PG: INSERT visiteur (+ appareil)
    API-->>U: 201 {accessToken 10 min} + Set-Cookie appareil (1 an) + refresh (30 j), tous deux HttpOnly, Secure, SameSite=Strict
```

## 2. Connexion Google facultative, à tout moment

```mermaid
sequenceDiagram
    autonumber
    participant U as Navigateur
    participant G as Google Identity Services
    participant API as API REST
    participant AC as acces

    U->>G: "Continuer avec Google" (nonce généré par le serveur)
    G-->>U: idToken
    U->>API: POST /api/v1/acces/google {idToken, nonce} (Bearer visiteur)
    API->>AC: LierGoogleUseCase
    AC->>AC: vérifie signature (JWKS), iss, aud = GOOGLE_CLIENT_ID, exp, nonce
    AC->>AC: HMAC(sub) : déjà lié ailleurs → fusion vers ce visiteur, sanctions conservées
    AC->>AC: SanctionActivePort(sub) → 403 si sanction en cours
    API-->>U: 200 {accessToken} (le visiteur est désormais "fiable", ADR 0007)
```

Rien d'autre n'est conservé que le HMAC du `sub`. Ni e-mail, ni nom, ni photo.

## 3. Cas d'erreur

| Cas | Réponse |
|---|---|
| Turnstile invalide | `403`, l'utilisateur est invité à réessayer |
| Case 18 ans non cochée, ou règles non acceptées | `422` |
| Pays fermé (tous sont ouverts depuis l'ADR 0015) | `422` |
| Invitation invalide, épuisée ou expirée (phase A) | `403` |
| Appareil ou `sub` sous sanction | `403` avec la date de fin et le lien de contestation |
| Trop de créations | `429` + `Retry-After` |
| Jeton Google invalide ou `nonce` rejoué | `401` |
