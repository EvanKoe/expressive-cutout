# Expressive Cutout — website

The showcase site for the app, built with Astro, React and Tailwind in TypeScript.

Every React component is rendered to HTML at build time. No component uses a `client:*`
directive, so the published page ships no JavaScript.

```bash
npm install
npm run dev      # local server with hot reload
npm run build    # type-check, then write the static site to dist/
npm run preview  # serve dist/ locally
```

## Where things live

- `src/pages/index.astro` — the page; it optimises the screenshots and passes them down.
- `src/components/` — one React component per section, plus the shared pieces.
- `src/data/` — all copy, links, and icon paths. Edit text here, not in components.
- `src/styles/global.css` — fonts and the Material colour roles as Tailwind theme variables.
- `src/assets/screenshots/` — phone screenshots. Replace a file under the same name to update it.

## Deployment

Vercel, with **Root Directory** set to `website` and the production branch set to `dev`.
`vercel.json` skips the deployment when a commit changes nothing under `website/`.
