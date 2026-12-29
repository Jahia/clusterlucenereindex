package org.jahia.modules.lucenereindex.graphql;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import javax.jcr.RepositoryException;

import org.jahia.modules.graphql.provider.dxm.BaseGqlClientException;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.services.usermanager.JahiaUser;
import org.junit.Before;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;

public class ClusterLuceneReindexMutationTest {

    private ReindexManager manager;
    private JahiaUser administrator;
    private ClusterLuceneReindexMutation mutation;

    @Before
    public void setUp() {
        manager = mock(ReindexManager.class);
        when(manager.isCluster()).thenReturn(true);
        when(manager.getClusterNodeIds()).thenReturn(Arrays.asList("node-a", "node-b"));
        administrator = mock(JahiaUser.class);
        mutation = as(administrator);
    }

    private ClusterLuceneReindexMutation as(JahiaUser user) {
        return new ClusterLuceneReindexMutation(manager, () -> user, administrator::equals);
    }

    private void assertRefused(String code, ThrowingRunnable call) throws Exception {
        BaseGqlClientException ex = assertThrows(BaseGqlClientException.class, call);
        assertEquals(code, ex.getExtensions().get("code"));
        verify(manager, never()).putNodeForReindex(any(), anyBoolean());
        verify(manager, never()).reindexFull(anyBoolean());
    }

    @Test
    public void everyFieldRequiresTheAdminUsersPermission() {
        ClusterLuceneReindexQueryTest.assertAdminUsersOnEveryField(ClusterLuceneReindexMutation.class, 2);
    }

    @Test
    public void reindexesAKnownNodeWithoutTheConsistencyCheckByDefault() throws Exception {
        assertTrue(mutation.reindexNode("node-a", null));

        verify(manager).putNodeForReindex("node-a", false);
    }

    @Test
    public void passesTheConsistencyCheckOfANode() throws Exception {
        assertTrue(mutation.reindexNode("node-b", true));

        verify(manager).putNodeForReindex("node-b", true);
    }

    @Test
    public void refusesANodeThatIsNotInTheCluster() throws Exception {
        assertRefused("UNKNOWN_NODE", () -> mutation.reindexNode("node-z", false));
    }

    @Test
    public void refusesABlankNode() throws Exception {
        assertRefused("UNKNOWN_NODE", () -> mutation.reindexNode("  ", false));
        assertRefused("UNKNOWN_NODE", () -> mutation.reindexNode(null, false));
    }

    @Test
    public void reindexesEveryNodeAndReturnsThem() throws Exception {
        when(manager.reindexFull(true)).thenReturn(Arrays.asList("node-a", "node-b"));

        assertEquals(Arrays.asList("node-a", "node-b"), mutation.reindexAllNodes(true));
    }

    @Test
    public void reindexesEveryNodeWithoutTheConsistencyCheckByDefault() throws Exception {
        mutation.reindexAllNodes(null);

        verify(manager).reindexFull(false);
    }

    @Test
    public void refusesAUserWhoIsNotAServerAdministrator() throws Exception {
        JahiaUser user = mock(JahiaUser.class);

        assertRefused("ACCESS_DENIED", () -> as(user).reindexNode("node-a", false));
        assertRefused("ACCESS_DENIED", () -> as(user).reindexAllNodes(false));
    }

    @Test
    public void refusesACallWithoutUser() throws Exception {
        assertRefused("ACCESS_DENIED", () -> as(null).reindexAllNodes(false));
    }

    @Test
    public void refusesOutsideACluster() throws Exception {
        when(manager.isCluster()).thenReturn(false);

        assertRefused("NOT_A_CLUSTER", () -> mutation.reindexNode("node-a", false));
        assertRefused("NOT_A_CLUSTER", () -> mutation.reindexAllNodes(false));
    }

    @Test
    public void refusesWhenTheMembersOfTheClusterCannotBeRead() throws Exception {
        when(manager.getClusterNodeIds()).thenReturn(Collections.emptyList());

        assertRefused("NODES_UNAVAILABLE", () -> mutation.reindexNode("node-a", false));
        assertRefused("NODES_UNAVAILABLE", () -> mutation.reindexAllNodes(false));
    }

    @Test
    public void reportsAFailureOfTheRepository() throws Exception {
        doThrow(new RepositoryException("internal detail")).when(manager).putNodeForReindex("node-a", false);
        when(manager.reindexFull(false)).thenThrow(new RepositoryException("internal detail"));

        for (ThrowingRunnable call : Arrays.<ThrowingRunnable>asList(
                () -> mutation.reindexNode("node-a", false), () -> mutation.reindexAllNodes(false))) {
            BaseGqlClientException ex = assertThrows(BaseGqlClientException.class, call);
            assertEquals("QUEUE_FAILED", ex.getExtensions().get("code"));
            assertTrue(!ex.getMessage().contains("internal detail"));
        }
    }

    @Test
    public void failsWhenTheServiceIsMissing() {
        ClusterLuceneReindexMutation withoutService = new ClusterLuceneReindexMutation(null, () -> administrator, administrator::equals);

        BaseGqlClientException ex = assertThrows(BaseGqlClientException.class, () -> withoutService.reindexAllNodes(false));

        assertEquals("SERVICE_UNAVAILABLE", ex.getExtensions().get("code"));
    }
}
