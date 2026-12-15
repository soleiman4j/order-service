---
name: security-audit
description: Security verification checklist for JWT auth, refresh token rotation, tenant isolation, and rate limiting.
---

# Security Audit Skill

When auditing security in OrderFlow, verify:
1. **JWT & Keys**: Asymmetric signing uses private key only on the issuer and public key/JWKS verification on gateway/services; `iss`, `aud`, and `exp` are validated.
2. **Refresh Tokens & Sessions**: Refresh tokens are rotated on use, stored hashed (never plain text), and immediately invalidated upon reuse/logout.
3. **Tenant & Role Enforcement**: Customer queries/actions enforce ownership server-side (returning `404` for unauthorized order access); admin/product-manager endpoints enforce role checks.
4. **Rate Limiting & Fail-Closed**: Order creation rate limits enforce per-user quotas (`429` when exceeded) and fail closed (`503`) if Redis rate-limit backing is unavailable.
5. **No Hardcoded Secrets**: Keys, passwords, and tokens come from environment variables/config, never committed plaintext credentials.