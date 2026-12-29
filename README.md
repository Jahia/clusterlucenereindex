# clusterlucenereindex

A Jahia community module that lets a server administrator trigger a Lucene
re-indexation on the nodes of a Jahia cluster, individually or all at once.

## Requirements

- A Jahia **cluster**, version 8.2.3.11 or later. Outside a cluster, the page only says that there is no cluster.
- The `app-shell` module, version 4.1.0 or later. Jahia 8.2.3.x ships an earlier one, so install it from the
  Jahia store first. Without it, the module does not start.

You do not have to activate the module on a site. Versions up to 2.0.0 needed it on the **systemsite**: after an
upgrade you can leave that activation as it is, or remove it.

## How it works

- The page **Administration → Server → System Health → Cluster Lucene Index** lists the current
  cluster members, with a *Reindex* button for each one and a *Reindex all nodes* button. Each button
  asks for a confirmation.
- A request adds an entry to a small JCR queue under `/settings/reindexAdmin` (one
  `jnt:nodeToReindex` node that carries the id of the target cluster member).
- On every cluster node a background watchdog (`ClusterReindexationService`, scan interval
  configurable via OSGi, default 30s) polls the queue and, when it finds an entry for *its
  own* member id, triggers the local Lucene reindex and removes the entry. This is how each
  node reindexes its own search index.

## GraphQL API

The page uses this API, and a script can use it too:

```graphql
query {
  clusterLuceneReindex { isCluster nodes { id } }
}

mutation {
  clusterLuceneReindex { reindexNode(nodeId: "<cluster member id>", checkConsistency: false) }
}

mutation {
  clusterLuceneReindex { reindexAllNodes(checkConsistency: false) }
}
```

`reindexAllNodes` returns the ids of the members that it queued. A refusal has a stable `code` in the
`extensions` of the error: `ACCESS_DENIED`, `NOT_A_CLUSTER`, `NODES_UNAVAILABLE`, `UNKNOWN_NODE`,
`QUEUE_FAILED` or `SERVICE_UNAVAILABLE`.

## Consistency check

By default, a reindexation runs **no** repository consistency check. On a large repository
the check can take much longer than the reindexation itself (for example 13 h for the check
against about 1 h for the reindex).

To run the check after the reindexation, tick **Run a repository consistency check after the
reindexation** before you click a *Reindex* button. The choice is stored in the queue entry
(`checkConsistency` property), so the target cluster member applies it. If a member is
already queued, a new request with the check turns the check on for that entry.

## Permissions

The page and every field of the API require the **`adminUsers`** server-administration permission. To start a
reindex, the user must also be a member of the server administrators group.

## Build & test

Requires JDK 11 or later and Maven. Maven installs Node.js and Yarn for the interface.

```bash
mvn clean install   # runs the Java and the interface unit tests, and packages the bundle
yarn lint           # checks the interface code
yarn test           # runs the interface unit tests only
```

See [tests/README.md](tests/README.md) for the end-to-end tests.

## Known limitations

- The reindex queue has no automatic expiry: an entry queued for a cluster member that
  leaves the cluster before claiming it is not swept automatically.

See `CHANGELOG.md` for the detailed history.
