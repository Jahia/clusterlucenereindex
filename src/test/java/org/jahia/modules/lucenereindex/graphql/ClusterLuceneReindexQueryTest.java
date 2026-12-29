package org.jahia.modules.lucenereindex.graphql;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.jahia.modules.graphql.provider.dxm.BaseGqlClientException;
import org.jahia.modules.graphql.provider.dxm.security.GraphQLRequiresPermission;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.junit.Before;
import org.junit.Test;

import graphql.annotations.annotationTypes.GraphQLField;

public class ClusterLuceneReindexQueryTest {

    private ReindexManager manager;
    private ClusterLuceneReindexQuery query;

    @Before
    public void setUp() {
        manager = mock(ReindexManager.class);
        query = new ClusterLuceneReindexQuery(manager);
    }

    private List<String> ids() {
        return query.getNodes().stream().map(GqlClusterNode::getId).collect(Collectors.toList());
    }

    @Test
    public void everyFieldRequiresTheAdminUsersPermission() {
        assertAdminUsersOnEveryField(ClusterLuceneReindexQuery.class, 2);
    }

    @Test
    public void reportsWhetherTheServerIsClustered() {
        when(manager.isCluster()).thenReturn(true, false);

        assertTrue(query.isCluster());
        assertFalse(query.isCluster());
    }

    @Test
    public void listsTheClusterMembers() {
        when(manager.isCluster()).thenReturn(true);
        when(manager.getClusterNodeIds()).thenReturn(Arrays.asList("node-a", "node-b"));

        assertEquals(Arrays.asList("node-a", "node-b"), ids());
    }

    @Test
    public void listsNothingOutsideACluster() {
        when(manager.isCluster()).thenReturn(false);

        assertEquals(Collections.emptyList(), ids());
        verify(manager, never()).getClusterNodeIds();
    }

    @Test
    public void failsWhenTheMembersOfTheClusterCannotBeRead() {
        when(manager.isCluster()).thenReturn(true);
        when(manager.getClusterNodeIds()).thenReturn(Collections.emptyList());

        BaseGqlClientException ex = assertThrows(BaseGqlClientException.class, () -> query.getNodes());

        assertEquals("NODES_UNAVAILABLE", ex.getExtensions().get("code"));
    }

    @Test
    public void failsWhenTheServiceIsMissing() {
        ClusterLuceneReindexQuery withoutService = new ClusterLuceneReindexQuery(null);

        BaseGqlClientException ex = assertThrows(BaseGqlClientException.class, withoutService::isCluster);

        assertEquals("SERVICE_UNAVAILABLE", ex.getExtensions().get("code"));
    }

    static void assertAdminUsersOnEveryField(Class<?> type, int expectedFields) {
        List<Method> fields = Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(GraphQLField.class))
                .collect(Collectors.toList());
        assertEquals(expectedFields, fields.size());
        for (Method field : fields) {
            GraphQLRequiresPermission permission = field.getAnnotation(GraphQLRequiresPermission.class);
            assertNotNull(field.getName() + " declares no permission", permission);
            assertEquals("adminUsers", permission.value());
        }
    }
}
