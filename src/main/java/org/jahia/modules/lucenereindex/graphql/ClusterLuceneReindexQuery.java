package org.jahia.modules.lucenereindex.graphql;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.jahia.modules.graphql.provider.dxm.security.GraphQLRequiresPermission;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.modules.lucenereindex.graphql.ReindexGqlException.Code;

import graphql.annotations.annotationTypes.GraphQLDescription;
import graphql.annotations.annotationTypes.GraphQLField;
import graphql.annotations.annotationTypes.GraphQLName;

@GraphQLName("ClusterLuceneReindexQuery")
@GraphQLDescription("Cluster Lucene reindex queries")
public class ClusterLuceneReindexQuery {

    /** The permission of the administration page, required by every field of the API. */
    static final String PERMISSION = "adminUsers";

    private final ReindexManager reindexManager;

    ClusterLuceneReindexQuery(ReindexManager reindexManager) {
        this.reindexManager = reindexManager;
    }

    @GraphQLField
    @GraphQLName("isCluster")
    @GraphQLDescription("Whether this server is part of a cluster")
    @GraphQLRequiresPermission(PERMISSION)
    public boolean isCluster() {
        return requireManager(reindexManager).isCluster();
    }

    @GraphQLField
    @GraphQLName("nodes")
    @GraphQLDescription("The members of the cluster, empty outside a cluster")
    @GraphQLRequiresPermission(PERMISSION)
    public List<GqlClusterNode> getNodes() {
        if (!requireManager(reindexManager).isCluster()) {
            return Collections.emptyList();
        }
        return requireNodeIds(reindexManager).stream().map(GqlClusterNode::new).collect(Collectors.toList());
    }

    static ReindexManager requireManager(ReindexManager manager) {
        if (manager == null) {
            throw new ReindexGqlException(Code.SERVICE_UNAVAILABLE);
        }
        return manager;
    }

    static List<String> requireNodeIds(ReindexManager manager) {
        final List<String> ids = manager.getClusterNodeIds();
        if (ids.isEmpty()) {
            throw new ReindexGqlException(Code.NODES_UNAVAILABLE);
        }
        return ids;
    }
}
