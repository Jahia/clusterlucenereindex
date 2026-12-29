package org.jahia.modules.lucenereindex.graphql;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.jahia.services.usermanager.JahiaGroupManagerService;
import org.jahia.services.usermanager.JahiaUser;
import org.junit.Before;
import org.junit.Test;

public class ClusterLuceneReindexMutationExtensionTest {

    private JahiaGroupManagerService groups;
    private JahiaUser user;

    @Before
    public void setUp() {
        groups = mock(JahiaGroupManagerService.class);
        user = mock(JahiaUser.class, call -> {
            if ("isAdminMember".equals(call.getMethod().getName())) {
                // As the user of a real session does
                throw new UnsupportedOperationException("Site id not supported, use sitekey");
            }
            return RETURNS_DEFAULTS.answer(call);
        });
        when(user.getUsername()).thenReturn("anna");
    }

    @Test
    public void acceptsRoot() {
        when(user.isRoot()).thenReturn(true);

        assertTrue(ClusterLuceneReindexMutationExtension.isServerAdministrator(user, groups));
    }

    @Test
    public void acceptsAMemberOfTheServerAdministrators() {
        when(groups.isMember("anna", null, "administrators", null)).thenReturn(true);

        assertTrue(ClusterLuceneReindexMutationExtension.isServerAdministrator(user, groups));
    }

    @Test
    public void refusesAnyOtherUser() {
        assertFalse(ClusterLuceneReindexMutationExtension.isServerAdministrator(user, groups));
    }

    @Test
    public void refusesAUserOfASiteWithTheNameOfAServerAdministrator() {
        when(user.getRealm()).thenReturn("mySite");
        when(groups.isMember("anna", null, "administrators", null)).thenReturn(true);

        assertFalse(ClusterLuceneReindexMutationExtension.isServerAdministrator(user, groups));
    }
}
