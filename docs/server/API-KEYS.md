[English](API-KEYS.md) | [Español](API-KEYS.es.md)

# API-key authentication

API keys authenticate third-party clients against central over HTTPS. Each key belongs to one user. See [the complete route inventory](OPENAI-API.md) for supported OpenAI, Anthropic, Ollama and native inference/discovery routes and aliases.

Keys cannot manage users, workers, models, other keys, sessions, or the catalog, and cannot access metrics or slots, even when their owner is an administrator. Browser-origin requests remain unsupported. Models must support the requested inference operation.

## Create a key in Server Manager

Log in as administrator. Open **Users**, select the owner, and click **API keys…**. Choose **Create key**, enter a descriptive name and an expiration of 1–365 days (default 90). Copy the displayed key and save it securely: it is shown once. Use **Revoke selected** to revoke a key. The list contains metadata only; an existing secret cannot be recovered.

The key begins with `tng_`. Do not confuse it with a worker token or session token.

## Configure an integration

- Base URL: `https://YOUR-CENTRAL-HOST:PORT/v1`
- API key: the newly created TunasGrid key
- Model: an ID returned by `/v1/models`, already loaded on a usable worker

Example with the key supplied through an environment variable (never put real credentials in scripts or Git):

```bash
curl --cacert /path/to/central.pem \
  https://YOUR-CENTRAL-HOST:PORT/v1/models \
  -H "Authorization: Bearer $TUNASGRID_API_KEY"

curl --cacert /path/to/central.pem \
  https://YOUR-CENTRAL-HOST:PORT/v1/chat/completions \
  -H "Authorization: Bearer $TUNASGRID_API_KEY" \
  -H 'Content-Type: application/json' \
  -d '{"model":"YOUR-LOADED-MODEL-ID","messages":[{"role":"user","content":"Hello"}],"stream":false}'
```

Omit `--cacert` when the certificate is already trusted by your HTTP client. Never disable certificate verification. Streaming is supported by forwarding worker responses. API keys do not expire due to session inactivity; their explicit expiration still applies. Existing session-token authentication remains supported.

## Self-service REST endpoints

A user can manage their own keys after logging in with `POST /auth/login` and Basic username/password authentication. Use the returned **session token**, not an API key, for these operations:

| Method | Endpoint | Body |
| --- | --- | --- |
| GET | `/auth/api-keys` | None; lists only the current user's key metadata |
| POST | `/auth/api-keys` | `{"name":"My integration","expiresInDays":90}` |
| POST | `/auth/api-keys/revoke` | `{"id":"KEY-ID"}` |

Creation returns metadata and a `key` field containing the secret once. Listing returns `keys`; times are Unix milliseconds. Self-service always uses the authenticated owner, ignoring any requested username.

Administrators can use `/admin/api-keys?username=alice` to list another user's keys, POST `/admin/api-keys` with `username`, `name`, and `expiresInDays` to create, and POST `/admin/api-keys/revoke` with `username` and `id` to revoke. These require an administrator session and HTTPS.

## Storage and revocation

Central stores only SHA-256 hashes of random 256-bit secrets in owner-restricted `<server-data-dir>/api-keys.json`. Keep this file in secure backups; it is excluded from Git. Secrets are never included in listing results or logs. There is a limit of 100 stored keys per user and 10,000 total; revoke expired/unused records to free space.

Every request rechecks key expiration and owner credentials. Revocation, user deletion, disabling a user record, or resetting the owner's password prevents subsequent API-key authentication. Recreating a deleted username does not reactivate its old keys. Password changes invalidate existing keys; issue replacements. Already accepted/in-flight requests are not cancelled retroactively.

There are no per-key model restrictions or new rate/billing quotas in this feature. Keys can use any catalog model currently available through central. Existing request and worker limits still apply. API traffic is logged under its owner; it does not create a desktop session or appear as one in Active clients.
