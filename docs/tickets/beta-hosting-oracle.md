# Ticket: Host a beta on Oracle Cloud's free tier

Written 2026-12-03. Chosen: not started.

## Summary

Put the app on the web for beta testers, for free, with no domain bought yet. The whole stack runs on one
Oracle Cloud Always Free server, under k3s, with the helm charts we already test nightly on kind. The
EKS deploy in `decisions/deploy.md` stays the long-term target; this is the step before it.

## Why Oracle

Oracle's Always Free tier gives 4 ARM cores, 24GB of memory and 200GB of disk, for good. That fits the
whole stack: postgres, kafka, keycloak, the api's three roles, the shell and the four zones.

Considered and not chosen:

- **A home machine behind Tailscale Funnel or a Cloudflare tunnel.** Free and the quickest to start, but
  only up while that machine is, and not from a work laptop. Kept as the fallback for a planned session.
- **Free trial credits** (Google Cloud $300 for 90 days, Azure $200 for 30). Easy, but only free for a while.
- **Free managed services** (Neon, Supabase and the like). Nothing gives kafka or keycloak free, so it
  would mean replacing the outbox and the sign in.
- **EKS with RDS and MSK.** The proper target, but $300 to $500 a month before any traffic.
- **Render, Fly.io or Railway.** Their free tiers sleep, have no kafka, and do not fit eight services.

## The plan

- **k3s on the one server**, and the umbrella chart, `charts/skill2career`, unchanged.
- **A beta platform chart**, from `deploy-test/platform`: postgres and kafka on persistent volumes,
  keycloak, the gateway, and cert-manager. No wiremock and no test realm.
- **A free DuckDNS name**, eg `skill2career.duckdns.org`, with a Let's Encrypt certificate from
  cert-manager. A bought domain later changes only the host in the values and keycloak's redirect urls.
- **Gemini's free tier** for the agents, as today.

## Slices, each reviewed before the next

1. **ARM images.** Oracle's free servers are ARM, and `_image.yml` builds amd64 only. Build both, on
   GitHub's arm runners, which are free for a public repo. Both base images have arm builds. The nightly
   deploy test shows nothing broke.
2. **`decisions/hosting.md`.** The decision above, written like `deploy.md`.
3. **The beta platform chart and `values-beta.yaml`.**
4. **A beta keycloak realm.** No test users, and self sign up off, so testers are invited.
5. **A setup script and a runbook.** Install k3s, make the secrets on the server, `helm install`. A
   nightly `pg_dump` to Oracle's free object storage.
6. **Later: deploy from the pipeline**, a `helm upgrade` with the new digests once main passes.

## Things to watch

- **Sign up.** Oracle asks for a card to check who you are, and charges nothing on Always Free. Free ARM
  capacity can run out in busy regions, and the home region cannot be changed later, so choose it with
  care.
- **Idle servers are reclaimed.** Oracle may take back an Always Free server left almost idle for a week.
  The outbox relay, kafka and the hourly crawl should keep it busy enough.
- **Gemini's free tier.** Its rate limits slow CVs when several testers write at once; the retry topic
  covers that. Google may use what the free tier is sent to improve its models, and that includes
  testers' profiles and CVs, so testers are told before they sign up. A paid key ends this.
- **Personal data.** Testers' profiles are personal data: a short privacy note, and the backups kept safe.
- **Memory.** If it runs short, the api can run all three roles in one process
  (`APP_ROLES=api,cv-worker,job-worker`), which saves about 1GB.

## Before starting

- Make an Oracle Cloud account, choose the home region, and make an Ampere A1 server: 4 cores, 24GB.
- Claim a DuckDNS name and point it at the server's public IP.
- Get a Gemini API key from Google AI Studio.
