import {registry} from '@jahia/ui-extender';
import {Search} from '@jahia/moonstone';
import {ClusterLuceneReindexAdmin} from './ClusterLuceneReindex';

export default function register() {
    registry.add('adminRoute', 'clusterlucenereindex', {
        targets: ['administration-server-systemHealth:10'],
        requiredPermission: 'adminUsers',
        icon: <Search/>,
        label: 'clusterlucenereindex:label',
        isSelectable: true,
        render: () => <ClusterLuceneReindexAdmin/>
    });
}
