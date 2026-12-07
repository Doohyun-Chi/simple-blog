# Simple Blog

## Overview

Simple Blog is a blogging and wiki service based on markdown: a Spring Boot backend and a React frontend are in this single repo. It serves posts and pages, a bookshelf of books with reviews, bookmarks, likes, and an MCP server so AI clients can search, read and write posts.

* Reader site: [`https://www.chidoo.me`](https://www.chidoo.me)
* API host: [`https://blog.chidoo.me`](https://blog.chidoo.me)

## Features

### Writing

* Posts and pages written in Markdown with an MDX editor (tables, task lists, code blocks with syntax highlighting).
* Mermaid diagrams in fenced `mermaid` blocks, rendered in the post.
* draw.io diagrams edited in place and stored as media with their source.
* Image upload, a media gallery, and cleanup of images no post refers to any more.
* Draft, publish and unpublish. A post keeps its first publish time, and lists are ordered by it.
* Hash tags and a unique slug per post.

### Reading

* Home lists every post as cards (the same list as `/posts`, which defaults to rows); the info area on the right lists recent posts (your own when signed in) and recent bookmarks.
* Full post list in list or card view, 20 per page with next/prev manners.
* Keyword search over titles and content.
* Share buttons (copy link, LinkedIn) with a share page carrying Open Graph tags, and a SLUG button that copies the slug for MCP tools.
* RSS feed and sitemap.

### Social

* Likes for signed-in users, applied through a queue (Amazon SQS) so concurrent likes stay consistent. See [Architecture for LIKE social feature](https://www.chidoo.me/post/architecture-for-social-features "Architecture for LIKE social feature").
* Bookmarks with pinning and manual ordering.

### Bookshelf

* Books with cover preview, reading check-ins, insights and reviews, filtered by year.

### Personalization

* Nickname, site title and subtitle, and the slugs of the "about" and "workings" pages.
* A personal MCP access key that can be copied or revoked.

### MCP

The backend exposes an MCP server at `/mcp/v1` with tools such as `list_posts`, `search_posts`, `read_post`, `read_media_source`, `create_post` and `update_post`. Posts written through MCP are always drafts; publishing stays in the editor.

`update_post_section` edits one section of a draft: it replaces or appends to the section's body, and `newHeading` renames the section. A heading in the body must be deeper than the section, so subsections can be added, removed and renamed without rewriting the post; the headings outside the section change only with `update_post`.

When the MCP tools change, as `newHeading` did, the tool list a client has is out of date. After deploying the backend, reconnect the blog connector in each MCP client (disconnect and connect it again in Claude) so it reads `tools/list` again; until then the client does not offer the new argument.

## Architecture

```mermaid
flowchart LR
    R[Reader / Writer] --> FE[Frontend<br/>React + Vite]
    AI[MCP client] --> MCP[/mcp/v1/]
    FE --> API[/public/api/v1/]
    subgraph BE[Backend - Spring Boot]
      API
      MCP
      SHARE[/public/share/]
      C[Like consumer]
    end
    BE --> DB[(MySQL)]
    BE --> FS[(Media files)]
    API --> Q[[SQS]]
    Q --> C
    BE --> G[Google OAuth]
```

* **API contract first.** `be/apispec.yaml` (posts, pages, media, likes and more), `be/bookapispec.yaml` (books) and `be/mcpapispec.yaml` (MCP) are the only source of truth between BE and FE. A change goes spec → BE → FE.
* **Endpoint prefixes.** `/public/api/v{N}` for the frontend, `/internal/api/v{N}` for admin use, `/mcp/v{N}` for MCP.
* **Backend layers.** Controller / Service / Component / Repository, laid out flat under the application package. JPA with `ddl-auto=none`; the schema lives in `be/db/*.sql`.
* **Frontend layers.** Compositor (pages and layout), Component (markup), Model (state, hooks, API calls). Common UI comes from a separate design system package.

## Tech Stack

| Area          | Stack                                                                                               |
| ------------- | --------------------------------------------------------------------------------------------------- |
| Backend       | Spring Boot 4.1, Java 25, Gradle Wrapper, Spring Data JPA, Spring Security (Google OIDC), Jackson 3 |
| Database      | MySQL (H2 in tests)                                                                                 |
| Queue         | Amazon SQS Standard (AWS SDK v2)                                                                    |
| Frontend      | React 19, TypeScript, Vite, MDX Editor, Mermaid, Tabler Icons                                       |
| Design system | `design-system` package (Git tag dependency)                                                        |
| Contracts     | OpenAPI 3.1                                                                                         |

## Repository Layout

| Path                                                           | Role                                             |
| -------------------------------------------------------------- | ------------------------------------------------ |
| `be/`                                                          | Backend                                          |
| `be/db/`                                                       | Table DDL, one file per table, and `DBSCHEMA.md` |
| `be/apispec.yaml`, `be/bookapispec.yaml`, `be/mcpapispec.yaml` | API contracts                                    |
| `fe/`                                                          | Frontend                                         |
| `fe/DESIGN.md`                                                 | Screen design the frontend follows               |
| `CLAUDE.md`                                                    | Working rules and coding conventions             |
| `code-health.py`                                               | Coverage and complexity report                   |

## Getting Started

### Prerequisites

* JDK 25 (with Homebrew: `JAVA_HOME=/opt/homebrew/opt/openjdk@25`)
* Node.js and npm
* MySQL
* Optional: an AWS profile with access to an SQS queue for likes. Without a queue URL the server falls back to an in-memory queue.

### Database

Run the DDL in `be/db/` once. Hibernate does not create or change tables.

### Backend

```sh
cd be
./gradlew bootRun --args='--spring.profiles.active=local'   # http://localhost:8080
./gradlew test
./gradlew coverage   # JaCoCo report at build/reports/jacoco/test/html/index.html
```

### Frontend

```sh
cd fe
npm install
npm run dev     # http://localhost:5173
npm run lint
npm run build
```

### Configuration

Profiles: `local` for development, `prod` for production. Main keys:

| Key                                               | Meaning                                                                                 |
| ------------------------------------------------- | --------------------------------------------------------------------------------------- |
| `spring.datasource.*`                             | Database connection                                                                     |
| `simpleblog.auth.google.client-id`                | Google sign-in client. The client secret comes from the environment, never from a file. |
| `simpleblog.auth.allowed-emails`                  | Who may sign in to write                                                                |
| `simpleblog.auth.frontend-url`                    | Where the browser returns after sign-in                                                 |
| `simpleblog.cors.allowed-origin-patterns`         | The frontend origin                                                                     |
| `simpleblog.media.directory`                      | Where uploaded media files are stored                                                   |
| `simpleblog.history.directory` (`HISTORY_DIR`)    | Where the backup of each saved version of a post is stored (the post history)           |
| `simpleblog.aws.profile`, `simpleblog.aws.region` | AWS access for the like queue (production uses the instance role, no profile)           |
| `simpleblog.social.queue-url`                     | The like queue. Absent → in-memory queue                                                |
| `concurrent.max`                                  | How many saved posts are processed at once (thumbnail and summary). Default 4           |
| `ENFORCE_POST_MIGRATION` (blog.env)               | `true` → queue every post, page and template for processing and backup at start. Default false |

Secrets (OAuth client secret, database password, AWS keys) are kept out of the repository.

### Post processing

The thumbnail and the summary of a post are computed once after each save and kept in `TB_POST` (`THUMBNAIL_URL`, `POST_SUMMARY`);
the lists, the highlights and the share preview read them instead of the content. A post not processed yet has neither. The work
waits in an in-memory queue, so what is queued when the server stops is lost; the next save or the migration fills it again.

Deploying it to an existing database:

1. Apply the `ALTER TABLE TB_POST ADD COLUMN THUMBNAIL_URL ...` statement at the end of `be/db/TB_POST.sql` (the new code fails
   without the columns).
2. Add `ENFORCE_POST_MIGRATION=true` to `blog.env` and restart. Every post and page is processed once the application is ready.
3. When the log has no more `Post N was not processed` warnings, set it back to `false` or remove it. Left on, each start processes
   every post again; the result is the same, it only costs.

### Post history

Every save of a post, page or template leaves a backup of that version as a file, `{HISTORY_DIR}/{postId}/{version}-{status}.json`
(`status` is the code of the status: `draft`, `publish` or `private`). The backup is written after the save commits, off the request,
and nothing else records it: the version list is made from the file names and the timestamps of the files, and the time a reader sees
is the file's timestamp. Saves that follow one another before the backup ran leave out the version in between, and what waits in the
queue when the server stops is lost. Deleting a post removes its directory once the deletion commits. The author reads every version
at `GET /public/api/v1/post/{slug}/history`; anyone else only those saved as `publish`.

Deploying it:

1. Set `HISTORY_DIR` in `blog.env` (`deploy/blog.sh` creates the directory, and fails without the variable, as it does for `MEDIA_DIR`).
2. To back up what exists, add `ENFORCE_POST_MIGRATION=true` and restart: each post, page and template gets a backup of its current
   version, stamped with the time of the migration. A version that has a backup is never written again, so it may be run twice. Turn it off
   afterwards, as for the post processing above.
3. Moving the directory (or the files to another store) changes the timestamps; the `modifiedAt` in each file is the original save time.

## Development Conventions

The full rules are in `CLAUDE.md`. In short:

* One feature per branch; the branch is deleted after merging.
* Lines up to 150 characters, methods up to 20 lines, cyclomatic complexity up to 10.
* No `get` / `set` method prefixes; list lookups are named `listOf...`.
* Domain values are enums with `code()` / `of()` in BE and `as const` objects in FE, never compared as string literals.
* Changes to the common design system are confirmed first.

## How to Use

You can browse articles! That's the first usage you can get. However, you can do more by sharing your knowledge and thoughts in this space.

The BEST thing and more effective way is to make it your SSOT(Single Source of Truth) in developing your services by collaborating with AI. [I've shared some ideas how you can do that](https://www.chidoo.me/post/how-to-use-this-service-for-your-effectiveness).

Checkout: [https://www.chidoo.me/post/how-to-use-this-service-for-your-effectiveness](https://www.chidoo.me/post/how-to-use-this-service-for-your-effectiveness)


## License

Simple Blog is source-available, not open source in the OSI sense. Personal and noncommercial use is free under the [PolyForm Noncommercial License 1.0.0](LICENSE).
Commercial or enterprise use needs a separate commercial license from the owner. To ask for one, reach the owner through the GitHub profile [Doohyun-Chi](https://github.com/Doohyun-Chi).

Contributions are welcome under the terms in [CONTRIBUTING.md](CONTRIBUTING.md) and [CLA.md](CLA.md).
