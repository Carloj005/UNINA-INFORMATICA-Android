# UNINA Informatica — Cloudflare Worker Gateway (Issue & Allegati senza GitHub)

Worker gratuito (0 € garantiti, nessuna carta di credito) che permette all'app Android **UNINA Informatica** di:
- Caricare allegati in streaming (immagini, video, PDF, ZIP, documenti fino a **90 MB × 8 file**) su release mensili `inbox-YYYY-MM` del repository pubblico `Carloj005/UNINA-INFORMATICA-Uploads`.
- Creare GitHub Issues con preset strutturati sui repository `Carloj005/UNINA-INFORMATICA-Android` e `Carloj005/UNINA-INFORMATICA` senza richiedere login GitHub allo studente.

## Test locali
```bash
node --test test/worker.test.mjs
```

## Setup & Deploy su Cloudflare
1. Login su Cloudflare:
   ```bash
   npx wrangler login
   ```
2. Crea il namespace KV per il rate-limiting e incolla l'ID in `wrangler.toml`:
   ```bash
   npx wrangler kv namespace create RATE_LIMIT_KV
   ```
3. Configura i 2 secret cifrati (non vanno mai nel repository):
   ```bash
   npx wrangler secret put GITHUB_TOKEN
   npx wrangler secret put APP_SIGNING_SECRET
   ```
   Permessi minimi richiesti per il Fine-Grained PAT `GITHUB_TOKEN`:
   - `Carloj005/UNINA-INFORMATICA-Android`: **Issues (Read and write)**
   - `Carloj005/UNINA-INFORMATICA`: **Issues (Read and write)**
   - `Carloj005/UNINA-INFORMATICA-Uploads`: **Contents (Read and write)**
4. Deploy:
   ```bash
   npx wrangler deploy
   ```
