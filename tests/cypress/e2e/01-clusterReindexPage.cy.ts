// The module is deliberately not enabled on any site: a server administration page must not need it.
describe('Cluster Lucene Reindex - administration page', () => {
    const PAGE = '/jahia/administration/clusterlucenereindex';
    const TITLE = 'Cluster Lucene Reindexation';
    const NODES = ['cypress-node-a', 'cypress-node-b'];

    type Operation = {operationName?: string; variables?: Record<string, unknown>};
    const asList = <T>(body: T | T[]): T[] => (Array.isArray(body) ? body : [body]);

    /**
     * Replaces the answer of the server to one operation. The page can send several operations in one
     * request, so the others keep their real answer.
     */
    const stubOperation = (operationName: string, data: unknown) => {
        cy.intercept('POST', '**/modules/graphql', req => {
            const index = asList<Operation>(req.body).findIndex(operation => operation?.operationName === operationName);
            if (index < 0) {
                return;
            }

            req.alias = operationName;
            req.continue(res => {
                const answer = asList<{data: unknown; errors?: unknown}>(res.body)[index];
                answer.data = data;
                delete answer.errors;
            });
        });
    };

    // This harness has a single node. Only the list of the nodes is stubbed, so the real server refuses the
    // mutation, unless a test stubs that answer too. No test can start a reindex.
    const stubCluster = () => stubOperation('ClusterLuceneReindexCluster', {
        clusterLuceneReindex: {
            isCluster: true,
            nodes: NODES.map(id => ({id, __typename: 'ClusterLuceneReindexNode'})),
            __typename: 'ClusterLuceneReindexQuery'
        }
    });

    const visitPage = () => {
        cy.visit(PAGE);
        cy.contains('h1', TITLE).should('be.visible');
    };

    beforeEach(() => {
        cy.login();
    });

    it('opens from the server administration, without an iframe', () => {
        visitPage();

        cy.contains('Cluster Lucene Index').should('exist');
        cy.get('iframe[src*="clusterlucenereindex"]').should('not.exist');
    });

    it('reports a single node as not clustered, and offers no reindex', () => {
        visitPage();

        cy.get('[data-testid="clr-not-a-cluster"]').scrollIntoView();
        cy.get('[data-testid="clr-not-a-cluster"]').should('be.visible').and('contain', 'The current environment is not a cluster.');
        cy.get('[data-testid^="clr-reindex-"]').should('not.exist');
    });

    it('lists the nodes, and starts nothing when the confirmation is cancelled', () => {
        const isReindex = ({operationName}: Operation) => ['ClusterLuceneReindexNode', 'ClusterLuceneReindexAllNodes'].includes(operationName ?? '');
        let mutations = 0;
        cy.intercept('POST', '**/modules/graphql', req => {
            mutations += asList<Operation>(req.body).filter(isReindex).length;
        });
        stubCluster();
        visitPage();

        NODES.forEach(id => cy.contains('td', id).should('exist'));
        cy.get(`[data-testid="clr-reindex-${NODES[0]}"]`).click();
        cy.get('[role="dialog"]').should('contain', NODES[0]).and('contain', 'without a consistency check');
        cy.focused().should('contain', 'Cancel');
        cy.get('[role="dialog"]').contains('button', 'Cancel').click();
        cy.get('[role="dialog"]').should('not.exist');

        cy.get('[data-testid="clr-reindex-all"]').click();
        cy.get('[role="dialog"]').should('be.visible');
        cy.get('body').type('{esc}');
        cy.get('[role="dialog"]').should('not.exist').then(() => {
            expect(mutations, 'reindex requests').to.equal(0);
        });
    });

    it('sends the chosen node and the consistency check, and reports the request', () => {
        stubCluster();
        stubOperation('ClusterLuceneReindexNode', {
            clusterLuceneReindex: {reindexNode: true, __typename: 'ClusterLuceneReindexMutation'}
        });
        visitPage();

        cy.get('#checkConsistencyField').should('not.be.checked');
        cy.get('#checkConsistencyField').check();
        cy.get(`[data-testid="clr-reindex-${NODES[1]}"]`).click();
        cy.get('[role="dialog"]').should('contain', 'WITH a repository consistency check');
        cy.get('[data-testid="clr-confirm"]').click();

        cy.wait('@ClusterLuceneReindexNode').then(({request}) => {
            const sent = asList<Operation>(request.body).find(({operationName}) => operationName === 'ClusterLuceneReindexNode');
            expect(sent?.variables).to.deep.equal({nodeId: NODES[1], checkConsistency: true});
        });
        cy.contains('[role="status"]', `Reindexation requested for node ${NODES[1]}`).should('exist');
    });

    it('shows the refusal of the server to the user', () => {
        stubCluster();
        visitPage();

        cy.get('[data-testid="clr-reindex-all"]').click();
        cy.get('[data-testid="clr-confirm"]').click();

        cy.contains('[role="alert"]', 'This server is not part of a cluster.').should('exist');
    });
});
