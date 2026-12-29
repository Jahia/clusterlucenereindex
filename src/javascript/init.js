import {registry} from '@jahia/ui-extender';
import i18next from 'i18next';
import register from './ClusterLuceneReindex/register';

export default function init() {
    registry.add('callback', 'clusterlucenereindex', {
        targets: ['jahiaApp-init:50'],
        callback: async () => {
            await i18next.loadNamespaces('clusterlucenereindex');
            register();
        }
    });
}
