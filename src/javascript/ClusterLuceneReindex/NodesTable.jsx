import PropTypes from 'prop-types';
import {useTranslation} from 'react-i18next';
import {Button, Table, TableBody, TableBodyCell, TableHead, TableHeadCell, TableRow} from '@jahia/moonstone';
import styles from './ClusterLuceneReindex.module.scss';

export const NodesTable = ({nodes, labelledBy, isDisabled, onReindex}) => {
    const {t} = useTranslation('clusterlucenereindex');
    return (
        <Table aria-labelledby={labelledBy}>
            <TableHead>
                <TableRow>
                    <TableHeadCell scope="col">{t('nodes.id')}</TableHeadCell>
                    <TableHeadCell scope="col" width="200px">{t('nodes.action')}</TableHeadCell>
                </TableRow>
            </TableHead>
            <TableBody>
                {nodes.map(({id}) => (
                    <TableRow key={id}>
                        <TableBodyCell className={styles.clr_nodeId}>{id}</TableBodyCell>
                        <TableBodyCell width="200px">
                            <Button
                                size="big"
                                variant="outlined"
                                data-testid={`clr-reindex-${id}`}
                                label={t('nodes.reindex')}
                                aria-label={t('nodes.reindexNode', {id})}
                                isDisabled={isDisabled}
                                onClick={() => onReindex(id)}
                            />
                        </TableBodyCell>
                    </TableRow>
                ))}
            </TableBody>
        </Table>
    );
};

NodesTable.propTypes = {
    nodes: PropTypes.arrayOf(PropTypes.shape({id: PropTypes.string.isRequired})).isRequired,
    labelledBy: PropTypes.string.isRequired,
    isDisabled: PropTypes.bool.isRequired,
    onReindex: PropTypes.func.isRequired
};
