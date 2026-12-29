import {vi} from 'vitest';
import {fireEvent, render, screen, waitFor, within} from '@testing-library/react';
import {axe} from 'jest-axe';
import {useMutation, useQuery} from '@apollo/client';
import {ClusterLuceneReindexAdmin} from '../ClusterLuceneReindex';
import {REINDEX_NODE} from '../ClusterLuceneReindex.gql';

const clusterOf = (...ids) => ({clusterLuceneReindex: {isCluster: ids.length > 0, nodes: ids.map(id => ({id}))}});
const graphQLError = code => Object.assign(new Error('refused'), {graphQLErrors: [{extensions: code ? {code} : undefined}]});

describe('ClusterLuceneReindexAdmin', () => {
    let reindexNode;
    let reindexAllNodes;

    beforeEach(() => {
        reindexNode = vi.fn(() => Promise.resolve({data: {clusterLuceneReindex: {reindexNode: true}}}));
        reindexAllNodes = vi.fn(() => Promise.resolve({data: {clusterLuceneReindex: {reindexAllNodes: ['node-a', 'node-b']}}}));
        useQuery.mockReturnValue({data: clusterOf('node-a', 'node-b'), loading: false});
        useMutation.mockImplementation(document => [document === REINDEX_NODE ? reindexNode : reindexAllNodes, {loading: false}]);
        vi.spyOn(console, 'error').mockImplementation(() => {});
    });

    afterEach(() => {
        vi.restoreAllMocks();
    });

    const openNodeDialog = () => {
        fireEvent.click(screen.getByRole('button', {name: 'nodes.reindexNode {id=node-a}'}));
        return screen.getByRole('dialog');
    };

    const confirm = () => fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', {name: 'confirm.start'}));

    it('lists each cluster node with its action, without accessibility violation', async () => {
        const {container} = render(<ClusterLuceneReindexAdmin/>);

        expect(screen.getByRole('heading', {level: 1, name: 'title'})).toBeInTheDocument();
        expect(screen.getAllByRole('row')).toHaveLength(3);
        expect(screen.getByRole('button', {name: 'reindexAll'})).toBeEnabled();
        expect(await axe(container)).toHaveNoViolations();
    });

    it('says so outside a cluster, and offers no reindex', () => {
        useQuery.mockReturnValue({data: clusterOf(), loading: false});

        render(<ClusterLuceneReindexAdmin/>);

        expect(screen.getByText('notACluster')).toBeInTheDocument();
        expect(screen.queryByRole('button')).not.toBeInTheDocument();
    });

    it('shows a loader while it reads the cluster', () => {
        useQuery.mockReturnValue({loading: true});

        render(<ClusterLuceneReindexAdmin/>);

        expect(screen.getByTestId('loader')).toBeInTheDocument();
        expect(screen.queryByRole('button')).not.toBeInTheDocument();
    });

    it.each([['NODES_UNAVAILABLE', 'error.NODES_UNAVAILABLE'], [undefined, 'error.LOAD_FAILED']])('shows the reading error %s', (code, key) => {
        useQuery.mockReturnValue({loading: false, error: graphQLError(code)});

        render(<ClusterLuceneReindexAdmin/>);

        expect(screen.getByRole('alert')).toHaveTextContent(key);
    });

    it('asks for a confirmation, with Cancel focused, before it reindexes a node', async () => {
        render(<ClusterLuceneReindexAdmin/>);

        const dialog = openNodeDialog();

        expect(dialog).toHaveAccessibleName('confirm.titleNode');
        expect(dialog).toHaveAccessibleDescription('node-a confirm.withoutCheck');
        expect(within(dialog).getByRole('button', {name: 'confirm.cancel'})).toHaveFocus();
        expect(reindexNode).not.toHaveBeenCalled();
        expect(await axe(dialog)).toHaveNoViolations();
    });

    it('starts nothing when the user cancels, by the button or by Escape', () => {
        render(<ClusterLuceneReindexAdmin/>);

        fireEvent.click(within(openNodeDialog()).getByRole('button', {name: 'confirm.cancel'}));
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
        fireEvent.keyDown(openNodeDialog(), {key: 'Escape'});

        expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
        expect(reindexNode).not.toHaveBeenCalled();
    });

    it('reindexes the chosen node, without the consistency check by default', async () => {
        render(<ClusterLuceneReindexAdmin/>);

        openNodeDialog();
        confirm();

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('result.node {id=node-a}'));
        expect(reindexNode).toHaveBeenCalledExactlyOnceWith({variables: {nodeId: 'node-a', checkConsistency: false}});
        expect(reindexAllNodes).not.toHaveBeenCalled();
    });

    it('reindexes every node with the consistency check when it is ticked, and says so in the confirmation', async () => {
        render(<ClusterLuceneReindexAdmin/>);

        fireEvent.click(screen.getByRole('checkbox', {name: 'consistency.label'}));
        fireEvent.click(screen.getByRole('button', {name: 'reindexAll'}));
        expect(screen.getByRole('dialog')).toHaveAccessibleName('confirm.titleAll');
        expect(screen.getByRole('dialog')).toHaveAccessibleDescription('confirm.withCheck');
        confirm();

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('result.all {nodes=node-a, node-b}'));
        expect(reindexAllNodes).toHaveBeenCalledExactlyOnceWith({variables: {checkConsistency: true}});
        expect(reindexNode).not.toHaveBeenCalled();
    });

    it.each([
        ['UNKNOWN_NODE', 'error.UNKNOWN_NODE'],
        ['ACCESS_DENIED', 'error.ACCESS_DENIED'],
        ['SOMETHING_NEW', 'error.START_FAILED'],
        [undefined, 'error.START_FAILED']
    ])('shows the refusal %s to the user, and no success', async (code, key) => {
        reindexNode.mockRejectedValue(graphQLError(code));
        render(<ClusterLuceneReindexAdmin/>);

        openNodeDialog();
        confirm();

        await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent(key));
        expect(screen.getByRole('status')).toBeEmptyDOMElement();
    });

    it('disables every action while a request is sent', () => {
        useMutation.mockReturnValue([vi.fn(), {loading: true}]);

        render(<ClusterLuceneReindexAdmin/>);

        screen.getAllByRole('button').forEach(button => expect(button).toBeDisabled());
        expect(screen.getByRole('checkbox')).toBeDisabled();
    });

    it('names the page in the browser tab, and restores the title', () => {
        document.title = 'before';

        const {unmount} = render(<ClusterLuceneReindexAdmin/>);
        expect(document.title).toContain('title');
        unmount();

        expect(document.title).toBe('before');
    });
});
