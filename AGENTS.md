<!-- LOVABLE:BEGIN -->
> [!IMPORTANT]
> This project is connected to [Lovable](https://lovable.dev). Avoid rewriting
> published git history — force pushing, or rebasing/amending/squashing commits
> that are already pushed — as it rewrites history on Lovable's side and the
> user will likely lose their project history.
>
> Commits you push to the connected branch sync back to Lovable and show up in
> the editor, so keep the branch in a working state.

## What Lovable manages

Rules outside this block are the project's own. Change the pieces below in
Lovable, not by hand. With the [Lovable MCP](https://mcp.lovable.dev)
connected, `send_message` asks Lovable to do it; otherwise ask the user to
use the editor.

- **Database.** Do not add or edit `supabase/migrations/` or `drizzle/`.
  Ask Lovable to change the schema.
- **Generated files.** Do not edit a file whose header says it is automatically
  generated.
- **AI gateway.** Keep model calls on Lovable's gateway, and keep
  `LOVABLE_API_KEY` out of browser code.
- **Connectors.** Lovable provides native connectors. `list_connectors` shows
  which are enabled; `add_connector` only returns the dashboard link. When a
  connector is enabled, calls go through the connector gateway and need
  `LOVABLE_API_KEY`. When Lovable does not provide one, users can bring their
  own key and store it in Secrets.
- **Secrets.** Lovable manages them. Do not put secret values in the repo.
<!-- LOVABLE:END -->

## NOVA architecture
- Keep the web desktop at `/` with browser-safe app registry and immutable window operations in `src/lib/nova.ts`; this separates window lifecycle from app content.
- Keep session applications in `src/components/nova` and use shared semantic tokens in `src/styles.css`; all desktop windows share the same visual and interaction system.
- Hold imported File objects and notes only in session memory until a real persistence service is implemented; never present temporary memory as durable storage.
- Never represent browser application windows as isolated Android guests; native runtime capabilities require independently verified integration.
- Keep the native Kotlin/Compose Android app under `android/` and its CI pipeline in `.github/workflows/build-android-apk.yml`; this isolates Android Gradle builds from the TanStack Start web build.
