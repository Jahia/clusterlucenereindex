import PropTypes from 'prop-types';
import {useTranslation} from 'react-i18next';
import {Button, Modal, ModalBody, ModalFooter, ModalHeader, Typography} from '@jahia/moonstone';
import styles from './ClusterLuceneReindex.module.scss';

const TITLE_ID = 'clr-confirm-title';
const BODY_ID = 'clr-confirm-body';

/**
 * Confirmation of a reindex. Cancel comes first, because the Modal gives the focus to its first button.
 * Escape and a click outside cancel.
 */
export const ConfirmDialog = ({isOpen, nodeId, isConsistencyChecked, onCancel, onConfirm}) => {
    const {t} = useTranslation('clusterlucenereindex');
    return (
        <Modal isOpen={isOpen} size="small" aria-labelledby={TITLE_ID} aria-describedby={BODY_ID} onOpenChange={open => !open && onCancel()}>
            <ModalHeader id={TITLE_ID} title={t(nodeId ? 'confirm.titleNode' : 'confirm.titleAll')}/>
            <ModalBody>
                <div id={BODY_ID}>
                    {nodeId && <Typography className={styles.clr_nodeId}>{nodeId}</Typography>}
                    <Typography>{t(isConsistencyChecked ? 'confirm.withCheck' : 'confirm.withoutCheck')}</Typography>
                </div>
            </ModalBody>
            <ModalFooter className={styles.clr_dialogFooter}>
                <Button size="big" variant="outlined" label={t('confirm.cancel')} onClick={onCancel}/>
                <Button size="big" data-testid="clr-confirm" label={t('confirm.start')} onClick={onConfirm}/>
            </ModalFooter>
        </Modal>
    );
};

ConfirmDialog.propTypes = {
    isOpen: PropTypes.bool.isRequired,
    nodeId: PropTypes.string,
    isConsistencyChecked: PropTypes.bool.isRequired,
    onCancel: PropTypes.func.isRequired,
    onConfirm: PropTypes.func.isRequired
};
