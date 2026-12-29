import {useEffect, useState} from 'react';
import {useMutation, useQuery} from '@apollo/client';
import {useTranslation} from 'react-i18next';
import {Button, Header, LayoutContent, Loader, Paper, Typography} from '@jahia/moonstone';
import {GET_CLUSTER, REINDEX_ALL_NODES, REINDEX_NODE} from './ClusterLuceneReindex.gql';
import {ConfirmDialog} from './ConfirmDialog';
import {NodesTable} from './NodesTable';
import {errorKey} from './errorKey';
import styles from './ClusterLuceneReindex.module.scss';

const CLOSED = {isOpen: false, nodeId: null};
const NODES_TITLE_ID = 'clr-nodes-title';

export const ClusterLuceneReindexAdmin = () => {
    const {t} = useTranslation('clusterlucenereindex');
    const [isConsistencyChecked, setConsistencyChecked] = useState(false);
    const [request, setRequest] = useState(CLOSED);
    const [result, setResult] = useState(null);

    const {data, loading, error} = useQuery(GET_CLUSTER, {fetchPolicy: 'network-only'});
    const [reindexNode, {loading: isNodeSending}] = useMutation(REINDEX_NODE);
    const [reindexAllNodes, {loading: isAllSending}] = useMutation(REINDEX_ALL_NODES);

    useEffect(() => {
        const previousTitle = document.title;
        document.title = `${t('title')} — Jahia Administration`;
        return () => {
            document.title = previousTitle;
        };
    }, [t]);

    const cluster = data?.clusterLuceneReindex;
    const isCluster = Boolean(cluster?.isCluster);
    const isSending = isNodeSending || isAllSending;

    const start = async () => {
        const {nodeId} = request;
        setRequest(CLOSED);
        setResult(null);
        try {
            if (nodeId) {
                await reindexNode({variables: {nodeId, checkConsistency: isConsistencyChecked}});
                setResult({isError: false, text: t('result.node', {id: nodeId})});
            } else {
                const response = await reindexAllNodes({variables: {checkConsistency: isConsistencyChecked}});
                const nodes = response.data.clusterLuceneReindex.reindexAllNodes;
                setResult({isError: false, text: t('result.all', {nodes: nodes.join(', ')})});
            }
        } catch (err) {
            console.error('The reindex request failed', err);
            setResult({isError: true, text: t(errorKey(err, 'error.START_FAILED'))});
        }
    };

    const header = (
        <Header
            title={t('title')}
            mainActions={isCluster && (
                <Button
                    size="big"
                    data-testid="clr-reindex-all"
                    label={t('reindexAll')}
                    isDisabled={isSending}
                    onClick={() => setRequest({isOpen: true, nodeId: null})}
                />
            )}
        />
    );

    return (
        <LayoutContent hasPadding className={styles.clr_layout} header={header}>
            <div role="status" aria-live="polite" aria-atomic="true" className={styles.clr_message}>
                {result && !result.isError && <div className={`${styles.clr_alert} ${styles['clr_alert--success']}`}>{result.text}</div>}
            </div>
            <div role="alert" aria-live="assertive" aria-atomic="true" className={styles.clr_message}>
                {error && <div className={`${styles.clr_alert} ${styles['clr_alert--error']}`}>{t(errorKey(error, 'error.LOAD_FAILED'))}</div>}
                {result?.isError && <div className={`${styles.clr_alert} ${styles['clr_alert--error']}`}>{result.text}</div>}
            </div>

            {loading && (
                <div className={styles.clr_loading} role="status">
                    <span className={styles.clr_srOnly}>{t('loading')}</span>
                    <Loader size="big"/>
                </div>
            )}

            {cluster && !isCluster && (
                <Paper className={styles.clr_card}>
                    <Typography data-testid="clr-not-a-cluster">{t('notACluster')}</Typography>
                </Paper>
            )}

            {isCluster && (
                <Paper className={styles.clr_card}>
                    <Typography className={styles.clr_description}>{t('description')}</Typography>
                    <div role="note" className={`${styles.clr_alert} ${styles['clr_alert--warning']}`}>
                        <strong>{t('warningTitle')}</strong> {t('warning')}
                    </div>

                    <div className={styles.clr_option}>
                        <label className={styles.clr_checkboxLabel} htmlFor="checkConsistencyField">
                            <input
                                type="checkbox"
                                id="checkConsistencyField"
                                className={styles.clr_checkbox}
                                checked={isConsistencyChecked}
                                disabled={isSending}
                                aria-describedby="checkConsistencyHelp"
                                onChange={e => setConsistencyChecked(e.target.checked)}
                            />
                            {t('consistency.label')}
                        </label>
                        <p id="checkConsistencyHelp" className={styles.clr_hint}>{t('consistency.help')}</p>
                    </div>

                    <Typography component="h2" variant="subheading" weight="bold" id={NODES_TITLE_ID} className={styles.clr_sectionTitle}>
                        {t('nodes.title')}
                    </Typography>
                    <NodesTable
                        nodes={cluster.nodes}
                        labelledBy={NODES_TITLE_ID}
                        isDisabled={isSending}
                        onReindex={nodeId => setRequest({isOpen: true, nodeId})}
                    />
                </Paper>
            )}

            <ConfirmDialog
                {...request}
                isConsistencyChecked={isConsistencyChecked}
                onCancel={() => setRequest(CLOSED)}
                onConfirm={start}
            />
        </LayoutContent>
    );
};
