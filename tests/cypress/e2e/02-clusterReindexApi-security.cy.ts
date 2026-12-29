import gql from 'graphql-tag';
import {createUser, deleteUser} from '@jahia/cypress';

/**
 * The checks of the GraphQL API, on the real server. This harness has a single node, so no call can start
 * a reindex: an authorized one is refused because there is no cluster.
 */
describe('Cluster Lucene Reindex - API security', () => {
    const DENIED_USER = 'clrDeniedUser';
    const userSecret = `${Cypress._.random(1e9)}-Clr`;

    const QUERY = gql`query { clusterLuceneReindex { isCluster nodes { id } } }`;
    const REINDEX_NODE = gql`mutation { clusterLuceneReindex { reindexNode(nodeId: "any") } }`;
    const REINDEX_ALL = gql`mutation { clusterLuceneReindex { reindexAllNodes } }`;

    type GqlError = {message: string; extensions?: {code?: string}};
    type Result = {data?: {clusterLuceneReindex?: Record<string, unknown>}; errors?: GqlError[]; graphQLErrors?: GqlError[]};
    const errorsOf = (result: Result): GqlError[] => result.graphQLErrors ?? result.errors ?? [];

    const expectPermissionDenied = (result: Result) => {
        expect(errorsOf(result).map(({message}) => message).join(' ')).to.contain('Permission denied');
    };

    before(() => {
        cy.login();
        createUser(DENIED_USER, userSecret);
    });

    after(() => {
        cy.apolloClient();
        cy.login();
        deleteUser(DENIED_USER);
    });

    describe('a user without the adminUsers permission', () => {
        beforeEach(() => {
            cy.apolloClient({username: DENIED_USER, password: userSecret});
        });

        it('cannot read the cluster', () => {
            cy.apollo({query: QUERY, errorPolicy: 'all'}).then((result: Result) => expectPermissionDenied(result));
        });

        it('cannot reindex one node', () => {
            cy.apollo({mutation: REINDEX_NODE, errorPolicy: 'all'}).then((result: Result) => expectPermissionDenied(result));
        });

        it('cannot reindex every node', () => {
            cy.apollo({mutation: REINDEX_ALL, errorPolicy: 'all'}).then((result: Result) => expectPermissionDenied(result));
        });
    });

    describe('a server administrator', () => {
        const expectNotACluster = (result: Result) => {
            expect(errorsOf(result).map(({extensions}) => extensions?.code)).to.deep.equal(['NOT_A_CLUSTER']);
        };

        beforeEach(() => {
            cy.apolloClient();
        });

        it('reads that this server is not part of a cluster', () => {
            cy.apollo({query: QUERY}).then((result: Result) => {
                expect(result.data?.clusterLuceneReindex).to.deep.include({isCluster: false, nodes: []});
            });
        });

        it('gets a clear refusal to reindex one node outside a cluster', () => {
            cy.apollo({mutation: REINDEX_NODE, errorPolicy: 'all'}).then((result: Result) => expectNotACluster(result));
        });

        it('gets a clear refusal to reindex every node outside a cluster', () => {
            cy.apollo({mutation: REINDEX_ALL, errorPolicy: 'all'}).then((result: Result) => expectNotACluster(result));
        });
    });

    it('refuses a guest', () => {
        cy.clearCookies();
        cy.request({
            method: 'POST',
            url: '/modules/graphql',
            headers: {Origin: Cypress.config('baseUrl')},
            body: {query: 'mutation { clusterLuceneReindex { reindexAllNodes } }'},
            failOnStatusCode: false
        }).then(({body}) => {
            expect(body?.data?.clusterLuceneReindex?.reindexAllNodes ?? null).to.equal(null);
            expect(JSON.stringify(body)).to.contain('Permission denied');
        });
    });

    it('no longer serves the action of the earlier versions', () => {
        cy.login();
        cy.request({
            method: 'POST',
            url: '/cms/render/default/en/settings.clusterReindex.do',
            form: true,
            body: {action: 'reindexfull'},
            failOnStatusCode: false
        }).its('status').should('be.gte', 400);
    });
});
