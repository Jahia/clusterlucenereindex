package org.jahia.modules.lucenereindex.flow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;

import javax.jcr.RepositoryException;

import org.jahia.services.content.JCRNodeIteratorWrapper;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRPropertyWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for the dedup logic in {@link ReindexManager#addNodeForReindexIfAbsent},
 * the only non-static, non-cluster-bound business logic in the module. The JCR API is
 * interface-based so it mocks cleanly without any Jahia container initialisation.
 */
public class ReindexManagerTest {

    private static final String ADMIN_PATH = "/settings/reindexAdmin";
    private static final String NODE_TYPE = "jnt:nodeToReindex";
    private static final String PROP_NODE_ID = "nodeId";
    private static final String PROP_CHECK_CONSISTENCY = "checkConsistency";

    private ReindexManager manager;
    private JCRSessionWrapper session;
    private JCRNodeWrapper admin;

    @Before
    public void setUp() throws Exception {
        manager = new ReindexManager();
        session = mock(JCRSessionWrapper.class);
        admin = mock(JCRNodeWrapper.class);
        when(session.getNode(ADMIN_PATH)).thenReturn(admin);
    }

    // Built as a standalone local (never inside a when(...).thenReturn(...)) to avoid
    // Mockito's nested-stubbing (UnfinishedStubbingException) pitfall.
    private JCRNodeIteratorWrapper children(JCRNodeWrapper... nodes) {
        JCRNodeIteratorWrapper iterator = mock(JCRNodeIteratorWrapper.class);
        when(iterator.iterator()).thenReturn(Arrays.asList(nodes).iterator());
        return iterator;
    }

    private JCRNodeWrapper existingEntry(String nodeId) throws Exception {
        JCRNodeWrapper node = mock(JCRNodeWrapper.class);
        JCRPropertyWrapper prop = mock(JCRPropertyWrapper.class);
        when(prop.getString()).thenReturn(nodeId);
        when(node.getProperty(PROP_NODE_ID)).thenReturn(prop);
        return node;
    }

    @Test
    public void addsEntryWhenQueueIsEmpty() throws Exception {
        JCRNodeIteratorWrapper empty = children();
        when(admin.getNodes()).thenReturn(empty);
        JCRNodeWrapper created = mock(JCRNodeWrapper.class);
        when(admin.addNode(anyString(), eq(NODE_TYPE))).thenReturn(created);

        manager.addNodeForReindexIfAbsent(session, "node-a", false);

        verify(admin).addNode(anyString(), eq(NODE_TYPE));
        verify(created).setProperty(PROP_NODE_ID, "node-a");
        verify(created).setProperty(PROP_CHECK_CONSISTENCY, false);
        verify(created).saveSession();
    }

    @Test
    public void skipsWhenSameNodeIdAlreadyQueued() throws Exception {
        JCRNodeWrapper existing = existingEntry("node-a");
        JCRNodeIteratorWrapper queued = children(existing);
        when(admin.getNodes()).thenReturn(queued);

        manager.addNodeForReindexIfAbsent(session, "node-a", false);

        verify(admin, never()).addNode(anyString(), anyString());
    }

    @Test
    public void addsWhenOnlyADifferentNodeIdIsQueued() throws Exception {
        JCRNodeWrapper other = existingEntry("node-x");
        JCRNodeIteratorWrapper queued = children(other);
        when(admin.getNodes()).thenReturn(queued);
        JCRNodeWrapper created = mock(JCRNodeWrapper.class);
        when(admin.addNode(anyString(), eq(NODE_TYPE))).thenReturn(created);

        manager.addNodeForReindexIfAbsent(session, "node-a", false);

        verify(admin).addNode(anyString(), eq(NODE_TYPE));
        verify(created).setProperty(PROP_NODE_ID, "node-a");
    }

    @Test
    public void storesConsistencyCheckRequestOnNewEntry() throws Exception {
        JCRNodeIteratorWrapper empty = children();
        when(admin.getNodes()).thenReturn(empty);
        JCRNodeWrapper created = mock(JCRNodeWrapper.class);
        when(admin.addNode(anyString(), eq(NODE_TYPE))).thenReturn(created);

        manager.addNodeForReindexIfAbsent(session, "node-a", true);

        verify(created).setProperty(PROP_CHECK_CONSISTENCY, true);
        verify(created).saveSession();
    }

    @Test
    public void turnsOnConsistencyCheckOfAlreadyQueuedEntry() throws Exception {
        JCRNodeWrapper existing = existingEntry("node-a");
        JCRNodeIteratorWrapper queued = children(existing);
        when(admin.getNodes()).thenReturn(queued);

        manager.addNodeForReindexIfAbsent(session, "node-a", true);

        verify(admin, never()).addNode(anyString(), anyString());
        verify(existing).setProperty(PROP_CHECK_CONSISTENCY, true);
        verify(existing).saveSession();
    }

    @Test
    public void keepsConsistencyCheckOfAlreadyQueuedEntryWhenNotRequested() throws Exception {
        JCRNodeWrapper existing = existingEntry("node-a");
        JCRNodeIteratorWrapper queued = children(existing);
        when(admin.getNodes()).thenReturn(queued);

        manager.addNodeForReindexIfAbsent(session, "node-a", false);

        verify(existing, never()).setProperty(eq(PROP_CHECK_CONSISTENCY), anyBoolean());
        verify(existing, never()).saveSession();
    }

    /** Stands in for the Karaf Cellar node, which the manager reads by reflection. */
    public static class FakeClusterNode {
        private final String id;

        public FakeClusterNode(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }
    }

    private ReindexManager managerWithNodes(String... ids) {
        ReindexManager spied = spy(new ReindexManager());
        LinkedHashSet<Object> nodes = new LinkedHashSet<>();
        for (String id : ids) {
            nodes.add(new FakeClusterNode(id));
        }
        doReturn(nodes).when(spied).getClusterNodes();
        return spied;
    }

    @Test
    public void listsTheResolvedNodeIdsInAStableOrder() {
        assertEquals(Arrays.asList("node-a", "node-b"), managerWithNodes("node-b", null, "node-a").getClusterNodeIds());
    }

    @Test
    public void listsNoNodeWhenTheClusterManagerIsUnavailable() {
        ReindexManager spied = spy(new ReindexManager());
        doReturn(Collections.emptySet()).when(spied).getClusterNodes();

        assertEquals(Collections.emptyList(), spied.getClusterNodeIds());
    }

    @Test
    public void fullReindexQueuesEveryNodeAndReturnsThem() throws Exception {
        ReindexManager spied = managerWithNodes("node-a", "node-b");
        doNothing().when(spied).putNodeForReindex(anyString(), anyBoolean());

        assertEquals(Arrays.asList("node-a", "node-b"), spied.reindexFull(true));

        verify(spied).putNodeForReindex("node-a", true);
        verify(spied).putNodeForReindex("node-b", true);
    }

    @Test
    public void fullReindexStillQueuesTheOtherNodesWhenOneFailsAndReportsIt() throws Exception {
        ReindexManager spied = managerWithNodes("node-a", "node-b");
        doThrow(new RepositoryException("boom")).when(spied).putNodeForReindex("node-a", false);
        doNothing().when(spied).putNodeForReindex("node-b", false);

        RepositoryException ex = assertThrows(RepositoryException.class, () -> spied.reindexFull(false));

        assertTrue(ex.getMessage().contains("node-a"));
        verify(spied).putNodeForReindex("node-b", false);
    }
}
