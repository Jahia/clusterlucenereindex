import {render, screen} from '@testing-library/react';
import {registry} from '@jahia/ui-extender';
import register from '../register';

describe('register', () => {
    it('keeps the key, the place and the permission of the menu entry, and renders the page without an iframe', () => {
        register();

        const [type, key, route] = registry.add.mock.calls[0];
        expect([type, key]).toEqual(['adminRoute', 'clusterlucenereindex']);
        expect(route).toMatchObject({
            targets: ['administration-server-systemHealth:10'],
            requiredPermission: 'adminUsers',
            label: 'clusterlucenereindex:label',
            isSelectable: true
        });
        expect(route.iframeUrl).toBeUndefined();
        expect(route.render).toBeTypeOf('function');
        render(route.icon);
        expect(screen.getByTestId('icon-search')).toBeInTheDocument();
    });
});
