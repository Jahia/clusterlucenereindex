# Changelog

All notable changes to the clusterlucenereindex module are documented in this file.

## [Unreleased]

### Changed
- **The administration page is now native.** A React page replaces the two JSPs and the iframe, at the
  same place in the menu. It is available in English, French and German, and asks for a confirmation
  before each reindex.
- **The module no longer has to be activated on the systemsite.** An existing activation can stay.
- **The module now requires Jahia 8.2.3.11 and `app-shell` 4.1.** Install `app-shell` 4.1.0 or later
  first: Jahia 8.2.3.x ships an earlier version.
- **A request that cannot be stored is now reported to the user**, not only to the server log.
- **A reindexation no longer forces a consistency check** ([#2](https://github.com/Jahia/clusterlucenereindex/issues/2)).
  The watchdog now calls `JahiaRepositoryImpl.scheduleReindexing(boolean)` instead of
  `scheduleReindexing()`, which always ran the check. On a large repository the check can take
  much longer than the reindex. A new checkbox, unchecked by default, lets the administrator
  turn the check on, as in Jahia Tools. The choice is stored on the queue entry
  (`jnt:nodeToReindex`, new optional `checkConsistency` property), so the target member applies
  it. Entries queued by an older version run no check.

### Added
- **A GraphQL API**, `clusterLuceneReindex`, on `Query` and `Mutation`. It lists the cluster members and
  starts a reindex.

### Removed
- **The `clusterReindex` action.** A script that posted to `settings.clusterReindex.do` must use the
  GraphQL API.

### Security
- **A reindex request for an unknown cluster member is refused**, instead of being queued for ever.
- **The `clusterReindex` action now requires the `adminUsers` permission.** Triggering a
  (cluster-wide) Lucene reindex is a heavy, privileged operation; previously the action
  declared no required permission, so the Jahia dispatcher let any authenticated user
  invoke it (a denial-of-service vector). The UI-side checks only hid the button. The
  action input (`nodeId`) is also trimmed and rejected when blank.

### Fixed
- **A reindex can be started again on Jahia 8.2.3.11.** The administrator check of the `clusterReindex`
  action always failed there with an error 500 (`Site id not supported, use sitekey`), so no request was
  queued. The GraphQL API reads the server administrators group instead.
- **The menu entry of the module has an icon** in the server administration.
- **Reindex requests are no longer silently lost.** The watchdog now schedules the local
  reindex *before* removing the queue entry, so a failure while scheduling no longer drops
  the request. The Jackrabbit repository cast is guarded with `instanceof` and logs a clear
  error instead of throwing `ClassCastException` if the internal type ever changes.
- **The watchdog can no longer die silently.** `java.util.Timer` was replaced with a
  `ScheduledExecutorService` (single named daemon thread, fixed delay); every periodic run
  is wrapped so that no exception can cancel all future runs.
- **Null-safety around cluster discovery.** When Karaf Cellar is unavailable, or a cluster
  member id cannot be resolved, the module now logs an actionable warning and skips that
  member instead of writing a `null` id or letting a `NullPointerException` bubble through a
  broad catch.
- Reindex queue node names use a UUID suffix instead of `System.currentTimeMillis()`,
  removing a name-collision risk when two requests are queued within the same millisecond.

### Accessibility / UX
- The reindex buttons now ask for confirmation before triggering the operation, show an
  in-progress message and disable themselves while the request is in flight.
- The cautionary banner uses `role="note"` (it is static, not a live alert) with a darker
  red that meets the enhanced (AAA) contrast threshold against white text.
- Cluster member ids are HTML-escaped (`fn:escapeXml`) wherever they are rendered.
- Keyboard form submission is honoured via the event `submitter`; the live-status region no
  longer carries conflicting child roles.
- The "not a cluster" message is a paragraph rather than a heading.

### Changed / Removed
- Extracted the queue dedup logic into a package-private `addNodeForReindexIfAbsent` method
  and narrowed reflection error handling to `ReflectiveOperationException`.
- Removed dead template scaffolding: the broken `virtualsite` "Settings example" view (it
  emitted a nested full HTML document) and the unused `rules.drl.disabled` /
  `clusterlucenereindex.tld.disabled` placeholders.

### Tests
- Added JaCoCo coverage and the first `ReindexManager` unit tests (dedup logic, mocked JCR
  session) and a blank-`nodeId` case for `ReindexAction`.

### Known limitations
- UI strings in the JSP views are still hardcoded English; full externalisation into the
  `clusterlucenereindex*.properties` bundles is deferred (it could not be render-validated
  in the current build-only environment).
- The reindex queue has no time-to-live: an entry enqueued for a cluster member that leaves
  the cluster before claiming it is not swept automatically.
