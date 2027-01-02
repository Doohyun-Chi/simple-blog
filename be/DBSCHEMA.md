# DB Schema
Basic object definition and schema guidelines
- table name begins with `tb_`
- index name begins with `idx_`
- full name in English if possible
- underscore(`_`) as the space separator for the name
- All object and column and field names are defined in the uppercase, no lowercase.
- Even if foreign key is defined, there should be no constraints regarding references.


## Media handling schema
table name: tb_media
columns
- id: unique identifier
- slug: unique human readable name and references
- provider: internal for a library image residing in the server, content for an image made for one post such as a draw.io
  diagram, external for the outside such as URL
- mime_type: resource mime type for internal, otherwise URL
- location: file path or URL for external
- thumbnail: thumbnail image url especially for YouTube URL
- source_type: kind of the editable source kept beside the file, such as drawio; null when there is none. The source
  itself is not in the table: it is a file in the media directory named like location with the type's extension
  (`{uuid}.png` → `{uuid}.drawio`). Beside it is the source made simple for an AI reader, with the type's simplified
  extension (`{uuid}.drawio.ai`)
- date: registered datetime in KST
- owner_id: registered User ID

indexes
- unique index for id as the primary key
- unique index for slug for reference
- index for date for retrieval

## User management schema
table name: tb_user
columns
- id: unique identifier, 1~100 are reserved and increment begins from 101
- email: unique user's email
- provider: google or naver or etc.
- registered_date: registered datetime in KST

indexes
- unique index for id as the primary key
- unique index for email

default reserved data entry
- id 1, email: doohyunchi@gmail.com

## Post scheme
table name: tb_post
columns
- id: unique identifier
- slug: post slug, unique identifier in string
- title: mandatory post title
- status: draft / private / publish, nothing else (PostStatus)
- type: post, page or template, nothing else (PostType). A template is the starting point of new posts; see tb_post_template
- no CHECK constraint on any column, status and type included
- content: longtext for markdown contents
- author_id: user id referenced from tb_user
- author_nick: user's nick name configured in the tb_user. If not specified, null as well.
- hash_tags: hash tags in text, split by comma or whitespace, each token with its leading # removed (see Hashtag scheme). Kept as the author wrote it; tb_hashtag and tb_hashtag_ref are derived from it
- sns_link: linked LinkedIn link if exists
- created_datetime: datetime in KST
- published_datetime: datetime in KST, set when the post is first published and kept when it goes back to draft; null until then
- modified_datetime: datetime in KST
- version: bigint unsigned, 0 for a new post and 1 more with each save; the optimistic lock (JPA `@Version`) and the number the editor and MCP send back to prove what they read. Default 0.
- modified_source: where the last save came from, `editor` or `mcp` (PostSource); null for a row saved before it was recorded. No check constraint.
- thumbnail_url: the source of the first image of the content, as written there (internal, external or relative; a relative one is kept as is and completed with the request origin when read). Null until the post is processed or when the content has no image. Filled after each save by the post processing, never by the save itself
- post_summary: the first 200 characters of the content as plain text, as the list cards and the share preview show it. Null until the post is processed. Filled together with thumbnail_url

The two processed columns are written with a plain UPDATE that leaves version, modified_datetime and modified_source as they are: a processing is not an edit and must not make the editor's next save a conflict.

indexes
- unique index for id
- unique index for slug
- created_datetime for descending query
- published_datetime for descending query
- clustered index for type for query
- clustered index for status for query

## Post template scheme
table name: tb_post_template, one row per tb_post row of type template, for listing templates without reading tb_post
columns
- post_id: the id of the template's tb_post row, the primary key
- slug: kept equal to tb_post.slug
- status: kept equal to tb_post.status
- author_id: kept equal to tb_post.author_id
- template_name: the name shown in the template list; the title of the tb_post row follows it
- purpose: what the template is for, optional
- title_pattern: VARCHAR(130), null when none. The title a new post starts with, with the placeholders `{yyyy}` `{mm}` `{dd}` `{ww}` `{author}` filled when the post is started. As long as a title may be
- slug_pattern: VARCHAR(200), null when none. The slug a new post starts with, with `{yyyy}` `{mm}` `{dd}` `{ww}` filled; `{author}` is not allowed. As long as a slug may be
- modified_datetime: kept equal to tb_post.modified_datetime

The copied columns are written in the same transaction as the tb_post row; the row is removed with it.

The patterns are the only place a title or slug pattern is kept. The hash tag pattern is not a column: it is the `hash_tags` of the template's tb_post row, whose placeholders are filled when a post is started. A blank pattern is saved as null. Existing rows keep null in both columns.

indexes
- unique index for post_id as the primary key
- unique index for slug
- author_id and modified_datetime for a user's own templates, newest first
- status and modified_datetime for the published templates of others

## Post integration scheme
See the blog post `architecture-for-decision-records`. An integration connects an extra feature to a post or a template; the
rows of tb_post keep their columns.

table name: tb_post_integration, one row per integration connected to a tb_post row (a post or a template)
columns
- post_id: ID of the post or template from tb_post
- integration_type: VARCHAR(20), the kind of the integration, `ARCHITECTURE` only for now (IntegrationType). No CHECK constraint
- created_datetime: datetime in KST when it was connected; a save that keeps the integration keeps it

A row is added when an integration is connected and removed when it is disconnected, in the same transaction as the save of the
post or template. A post with no row is a plain post, so existing posts need no data.

indexes
- primary key composite with post_id and integration_type: one row per post and integration, and a post's integrations are read by it

No foreign key holds post_id. Deleting a post removes its rows. The DDL is applied to production by hand.

## Architecture decision schema
See the blog post `architecture-for-decision-records`. The questions of an architecture document, the decisions and opinions
on them and the history of both. All datetimes are KST. No foreign key and no CHECK constraint hold any column. Deleting the
post keeps the rows of all three tables; they are then shown to nobody. The DDL is applied to production by hand.

table name: tb_decision_issue, one row per question; the start of a thread of decisions
columns
- id: unique identifier
- post_id: ID of the architecture document from tb_post
- issue_number: INT UNSIGNED, not null, the number people see: starts at 1 in each post and never changes. Given under the post
  lock as the highest number of the post plus 1. Issues are never removed, so no number is used again
- post_title: VARCHAR(130), the title of the post when the issue was raised
- question: VARCHAR(1000), plain text, what has to be decided
- author_kind: VARCHAR(10), USER or AGENT (AuthorKind)
- author_id: user ID from tb_user: the user, or the owner of the MCP key
- agent_name: VARCHAR(50), the agent that raised it; null for a person
- created_datetime: datetime
- synced_decision_id: ID from tb_decision of the decision written into the document; null before that
- synced_anchor: VARCHAR(255), the heading line of the section it was written into; null before that
- synced_version: the version of the post that holds it; null before that
- synced_datetime: datetime it was recorded; null means not written into the document

indexes
- unique index for id as the primary key
- unique composite index with post_id and issue_number: lists the issues of a post and keeps the number unique in it

A table made before issue_number is changed once, by hand, with no BE writing to it. The numbers follow the id order of each post:

```sql
ALTER TABLE TB_DECISION_ISSUE ADD COLUMN ISSUE_NUMBER INT UNSIGNED NULL AFTER POST_ID;
UPDATE TB_DECISION_ISSUE i
  JOIN (SELECT ID, ROW_NUMBER() OVER (PARTITION BY POST_ID ORDER BY ID) AS N FROM TB_DECISION_ISSUE) n ON n.ID = i.ID
  SET i.ISSUE_NUMBER = n.N;
ALTER TABLE TB_DECISION_ISSUE
  MODIFY COLUMN ISSUE_NUMBER INT UNSIGNED NOT NULL COMMENT 'the number of the issue in its post, from 1',
  ADD UNIQUE INDEX IDX_TB_DECISION_ISSUE_POST_NUMBER (POST_ID, ISSUE_NUMBER);
ALTER TABLE TB_DECISION_ISSUE DROP INDEX IDX_TB_DECISION_ISSUE_POST;
```

table name: tb_decision, one row per decision or opinion of an issue, read in id order. Only status ever changes
columns
- id: unique identifier
- issue_id: ID from tb_decision_issue
- content: text, plain text, the decision or the opinion
- rationale: text, plain text, why; required of an agent's decision, otherwise may be null
- context_anchor: VARCHAR(255), the heading line of the section it was decided from; required of an agent's decision
- context_version: the version of the post read for it; null when context_anchor is null
- status: VARCHAR(10), PENDING, DECIDED, APPLIED, REVOKED or OPINION (DecisionStatus). An OPINION stays one
- author_kind: VARCHAR(10), USER or AGENT
- author_id: user ID from tb_user
- agent_name: VARCHAR(50), null for a person
- created_datetime: datetime

indexes
- unique index for id as the primary key
- index for issue_id: reads the thread of an issue

table name: tb_decision_event, the history of issues and decisions; a row is never changed or removed
columns
- id: unique identifier, ascending; the cursor of a reader following a post. The events of one post are committed in id order
- issue_id: ID from tb_decision_issue
- decision_id: ID from tb_decision; null for the event of raising an issue
- action: VARCHAR(10), CREATE, APPROVE, REVOKE, APPLY or SYNC (DecisionAction). SYNC records that the document was updated, with
  the id of the written decision, in the transaction that changes synced_*; it changes no status
- status: VARCHAR(10), nullable, the status of the decision right after this event: PENDING, DECIDED, APPLIED, REVOKED or OPINION
  (DecisionStatus). Null for the raising of an issue, and for local test rows written before the column. Never changed afterwards.
  A decision waited for a person from its CREATE event with status PENDING until its next event, or until now when there is none.
  It differs from `status` in the answer of `list_decision_events`, which is the status of the decision now
- channel: VARCHAR(10), WEB, CONSOLE or MCP (DecisionChannel). APPROVE and REVOKE are WEB or CONSOLE, as only a person does them
- actor_kind: VARCHAR(10), USER or AGENT; USER for CONSOLE
- actor_id: user ID from tb_user
- agent_name: VARCHAR(50), the agent, also the one recording a CONSOLE answer; null for WEB
- created_datetime: datetime

indexes
- unique index for id as the primary key
- index for issue_id: reads the events of an issue and the new events of a post

## Worklog schema
See the blog post `architecture-for-decision-records`. The work done on an architecture document: who worked when, on what, with
how many tokens, and when nobody worked. All datetimes are KST, in whole seconds. No foreign key and no CHECK constraint hold any
column. Deleting the post keeps the rows of all four tables; they are then shown to nobody. The DDL is applied to production by hand.

table name: tb_worklog, one row per piece of work, from its opening until a person completes it; a post has at most one OPEN one
columns
- id: unique identifier
- post_id: ID of the architecture document from tb_post
- post_title: VARCHAR(130), the title of the post when the worklog was opened
- title: VARCHAR(200), the name of the work
- status: VARCHAR(10), OPEN or COMPLETED (WorklogStatus)
- created_datetime: datetime
- completed_user_id: user ID from tb_user who decided the completion; null before it
- completed_channel: VARCHAR(10), WEB or CONSOLE (DecisionChannel); null before the completion
- completed_datetime: datetime; null before the completion
- total_seconds: bigint, from the first start to the last end of the work, set at the completion; null before it
- worked_seconds: bigint, the union of the AGENT and HUMAN intervals, set at the completion; null before it

indexes
- unique index for id as the primary key
- composite index with post_id and status: finds the open worklog of a post

table name: tb_worklog_entry, one row per interval of a worklog, never changed or removed. The timeline is these rows by
started_datetime. AGENT and HUMAN rows are recorded as the work ends; STALLED rows are made at the completion
columns
- id: unique identifier
- worklog_id: ID from tb_worklog
- kind: VARCHAR(10), AGENT, HUMAN or STALLED (WorklogEntryKind)
- stage: VARCHAR(20), DESIGN, SPEC, BE, FE, REVIEW, FIX, USER_CHECK, RELEASE or RETRO (WorklogStage); null for STALLED
- summary: VARCHAR(1000), plain text, what was done; null for STALLED
- stall_reason: VARCHAR(10), DECISION, APPROVAL, CHECK or REVIEW (StallReason); null when unknown or not STALLED
- actor_id: user ID from tb_user: the user, or the owner of the MCP key; null for STALLED
- agent_name: VARCHAR(50), for AGENT the agent that worked, for HUMAN the agent that recorded it; null for STALLED
- session_id: VARCHAR(100), the session of the agent; null unless AGENT. Never sent to a client
- started_datetime: datetime
- ended_datetime: datetime
- active_seconds: bigint, the time the agent was active; null unless AGENT
- created_datetime: datetime

indexes
- unique index for id as the primary key
- composite index with worklog_id and started_datetime: reads the timeline

table name: tb_worklog_usage, the calls and tokens of an AGENT entry, one row per model
columns
- entry_id: ID from tb_worklog_entry
- model: VARCHAR(100), the model, or the agent's name when the model is not known
- call_count: bigint
- output_tokens: bigint
- cache_read_tokens: bigint
- cache_write_tokens: bigint
- uncached_input_tokens: bigint

indexes
- primary key composite with entry_id and model

table name: tb_worklog_ref, what an entry rests on; several per entry
columns
- id: unique identifier
- entry_id: ID from tb_worklog_entry
- kind: VARCHAR(10), COMMIT, PR or DECISION (WorklogRefKind)
- ref_value: VARCHAR(500), the commit hash or the URL of the pull request; null for DECISION
- decision_id: ID from tb_decision; null unless DECISION

indexes
- unique index for id as the primary key
- index for entry_id: lists the references of an entry
- index for decision_id: finds the work related to a decision

## Notification inbox scheme
See the blog post `architecture-for-notification`. The alerts of each user about posts, comments, decisions and circles; no other
table keeps them. All datetimes are KST. No foreign key and no CHECK constraint hold any column. The DDL is applied to production
by hand.

table name: tb_user_inbox, one row per alert of one user
columns
- id: unique identifier
- user_id: user ID from tb_user who receives the alert
- post_id: ID from tb_post of the post the alert is about; null when it is about no post (a circle invitation, a new member)
- actor_id: user ID from tb_user who made the change; for an agent, the owner of the MCP key
- actor_kind: VARCHAR(10), USER or AGENT (AuthorKind). With actor_id it tells who made the change
- created_datetime: when the change was made; a body change merged into the row moves it to the latest change
- published_datetime: when the alert was shown to the user; null while it waits to be merged, which only a body change does
- read_datetime: when it was first read; null while unread, and null again when it is turned back to unread
- title: VARCHAR(100), a fixed phrase of the code for the sort of the alert, never holding a post title. An unread body change
  alert to merge into is found by it
- message: text, Markdown made by the server: who did what on which post or circle, with links to paths of the site only. Titles,
  circle names and nicks are escaped. No content of a comment or a post is copied into it

There is no column for the sort of the alert and none for the circle: the title and the message say both.

indexes
- unique index for id as the primary key
- composite index with user_id and created_datetime: lists a user's alerts
- composite index with user_id and read_datetime: counts a user's unread alerts
- index for published_datetime: finds the alerts waiting to be merged
- index for post_id: removes a post's alerts when it is deleted, without reading and locking the whole table

Every 5 minutes the waiting rows with the same user_id, post_id, actor_id and actor_kind become one alert. A published and unread
body change alert of the same four is updated instead of adding another one.

A read alert older than 1 month (created_datetime) is removed by a batch; an unread one stays. Deleting a post removes its rows.
Leaving a circle keeps them.

## Bookmark schema
table name: tb_bookmark
columns
- id: unique identifier
- post_id: bookmarked post ID
- post_slug: slug for the post, redundency for performance
- name: bookmark name, not null and it comes from the post's title at the registration time.
- sort_order: display order, integer and default is 0
- created_date: created date and time in KST
- owner_id: owner's user id

indexes
- unique index for id
- unique index with owner_id and post_id
- clustered index for owner_id and order

## Bookshelf scheme
table name: tb_book
columns
- id: unique identifier
- title: book name
- author: author and translator if it is translated book.
- bookstore_url: amazon or yes24 or others
- thumbnail_url: url for the book's thumbnail image
- description: short description from author/seller in text type
- insight: insight from the book by the reader in text type
- trackback_slug: review post about it
- registered_date: only date.
- reading_start_date: only date
- reading_complete_date: only date
- reader_id: user_id

indexes
- unique index for id
- index for registered_date with desc order

## User's personalization
table name: tb_user_setting
columns:
- user_id: unique identifier from the user table
- nick: personal nick name, default is null. Less than 60 chars. 
- main_theme: main title for the blog, less than 256 chars. Default is 'For Vibers'.
- sub_theme: sub title for the blog, less than 256 chars. Default is 'from Architecture to Daily logs'.
- about_name: display text for the about in the heading area, default is '나의 꿈'
- about_slug: slug for the about, default is 'about';
- working_name: display text for the working palce in the heading area, default is '제가 일하는 곳은?'
- working_slug: slug for the working place, default is 'my-working-places'
- idle_interval: minutes without typing after which the editor counts as idle and checks the post's version at the next keystroke. 1 to 60, checked by the backend, no check constraint. Default 5.
- mcp_access_key: access key such as jwt token, backend only manipulate it with revoke request.
- modified_date: datetime in KST for creation and modification.

## Post social (like) scheme
See the blog post `architecture-for-social-features`. A like is a request put on a queue; one consumer applies the
requests one at a time to these two tables in one transaction.

table name: tb_post_social
columns
- id: unique identifier
- post_id: liked post ID from tb_post
- user_id: user ID from tb_user who liked it
- issued_key: random UUID the backend issued for the request last applied to the row; the frontend polls with it
- is_valid: whether the like stands, default is true; a cancelled like is false until the hourly cleanup removes it
- requested_datetime: when the request last applied to the row was made (KST); an older request that arrives late is ignored

indexes
- unique index for id
- unique index for issued_key
- unique composite index with post_id and user_id: one row per user and post
- clustered index with post_id and is_valid to count and remove

table name: tb_post_social_stat
columns
- id: unique identifier
- post_id: post ID from tb_post
- social_count: number of the valid likes of the post, changed only when a row of tb_post_social changes its is_valid

indexes
- unique index for id
- unique index for post_id
- index for social_count: reads the posts with the most likes without sorting every row (GET /public/api/v1/highlights). The DDL is applied to production by hand.

Deleting a post removes its rows of both tables; no foreign key holds post_id.

## Hashtag scheme
See the blog post `architecture-for-hashtag`. The tags of the posts of type post (any status; pages and templates have none) are
derived from tb_post.hash_tags after each save, and rebuilt on demand by `PUT /internal/api/v1/hashtags`.

A tag is a token of hash_tags: split by comma or whitespace, the leading # removed, empty tokens dropped. Tags are the same word
regardless of case; the spelling saved first is the one shown.

table name: tb_hashtag
columns
- id: unique identifier
- tag_word: the spelling the tag was saved with first, kept for display
- tag_key: tag_word in lower case (`Locale.ROOT`), what lookups and the uniqueness use
- ref_count: number of the rows of tb_hashtag_ref of the tag, never negative. Changed only when a ref row is really inserted or deleted
  (`ref_count = ref_count + 1`, `- 1` only while above 0); never recounted with a group by except by the rebuild API
- created_datetime: datetime in KST

indexes
- unique index for id
- unique index for tag_key: case-insensitive uniqueness that does not depend on the collation (H2 in tests behaves the same)
- index for ref_count: reads the tags with the most posts without sorting every row (GET /public/api/v1/hashtags)

A row stays when its ref_count reaches 0; the tag cloud shows only the tags with ref_count above 0.

table name: tb_hashtag_ref
columns
- tag_id: tag ID from tb_hashtag
- post_id: post ID from tb_post

indexes
- primary key composite with tag_id and post_id: one row per tag and post, and the tag's posts are read by it
- index for post_id: finds the tags of a post when it is deleted

No foreign key and no CHECK constraint hold tag_id and post_id. Deleting a post removes its rows of tb_hashtag_ref and takes 1 from
the ref_count of each of their tags. The DDL is applied to production by hand.
