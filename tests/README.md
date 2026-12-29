# Tests

End-to-end tests for the `clusterLuceneReindex` module, using the `@jahia/cypress` harness.

Two options are available to run the tests, you can either run everything in Docker or only run Jahia in Docker and run the tests using your local node.

### Run all in Docker

Once you have a built test container, the entirety of the tests, from environment provisioning to report generation, can be executed using a single command.

```bash
# Build the test container
> bash ci.build.sh
# Execute the tests
> bash ci.startup.sh
```

This is the exact process used by CI. If you use this method locally, remember that you need to **rebuild the test container** (`bash ci.build.sh`) every time you change something under `tests/`, otherwise your change never makes it into the container.

### Run the tests on a local node

This is the method you will use when developing or debugging a single test.

```bash
# Fetch the necessary javascript dependencies
> yarn
# Run the docker environment, but without the tests
> ./ci.startup.sh notests
# Provision the environment and run the tests headless once
> ./env.run.sh
# Load the environment variables (needed in every new terminal)
> source set-env.sh
> yarn run e2e:debug
```

`baseUrl` is `http://localhost:8080`; the Jahia debug port `8000` (JPDA) is exposed.

## What's covered

The harness has a single Jahia node, and it does not enable the module on any site.

- `01-clusterReindexPage.cy.ts` - the page opens from the server administration without an iframe and
  reports that there is no cluster. With a stubbed list of nodes, it asks for a confirmation, sends the
  chosen node and option, and shows the refusal of the real server.
- `02-clusterReindexApi-security.cy.ts` - the GraphQL API refuses a guest and a user without the
  `adminUsers` permission, and answers an administrator that there is no cluster.

A real reindex needs a cluster with at least two nodes, so this suite does not start one.
