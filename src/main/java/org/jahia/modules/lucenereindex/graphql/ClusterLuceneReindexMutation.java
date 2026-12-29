package org.jahia.modules.lucenereindex.graphql;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.jcr.RepositoryException;

import org.jahia.modules.graphql.provider.dxm.security.GraphQLRequiresPermission;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.modules.lucenereindex.graphql.ReindexGqlException.Code;
import org.jahia.services.usermanager.JahiaUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import graphql.annotations.annotationTypes.GraphQLDescription;
import graphql.annotations.annotationTypes.GraphQLField;
import graphql.annotations.annotationTypes.GraphQLName;
import graphql.annotations.annotationTypes.GraphQLNonNull;

@GraphQLName("ClusterLuceneReindexMutation")
@GraphQLDescription("Cluster Lucene reindex mutations")
public class ClusterLuceneReindexMutation {

    private static final Logger logger = LoggerFactory.getLogger(ClusterLuceneReindexMutation.class);

    private final ReindexManager reindexManager;
    private final Supplier<JahiaUser> currentUser;
    private final Predicate<JahiaUser> isServerAdministrator;

    ClusterLuceneReindexMutation(ReindexManager reindexManager, Supplier<JahiaUser> currentUser,
            Predicate<JahiaUser> isServerAdministrator) {
        this.reindexManager = reindexManager;
        this.currentUser = currentUser;
        this.isServerAdministrator = isServerAdministrator;
    }

    @GraphQLField
    @GraphQLName("reindexNode")
    @GraphQLDescription("Requests the Lucene reindex of one cluster member. The member starts it at its next scan of the queue.")
    @GraphQLRequiresPermission(ClusterLuceneReindexQuery.PERMISSION)
    public boolean reindexNode(
            @GraphQLName("nodeId") @GraphQLNonNull @GraphQLDescription("Id of the cluster member") String nodeId,
            @GraphQLName("checkConsistency") @GraphQLDescription("Also run a repository consistency check after the reindex. Off by default, because it can take much longer than the reindex.") Boolean checkConsistency) {
        requireServerAdministrator();
        if (!requireClusterNodeIds().contains(nodeId)) {
            throw new ReindexGqlException(Code.UNKNOWN_NODE);
        }
        try {
            reindexManager.putNodeForReindex(nodeId, Boolean.TRUE.equals(checkConsistency));
            return true;
        } catch (RepositoryException ex) {
            logger.error("Cannot queue the reindex of node {}", nodeId, ex);
            throw new ReindexGqlException(Code.QUEUE_FAILED);
        }
    }

    @GraphQLField
    @GraphQLName("reindexAllNodes")
    @GraphQLDescription("Requests the Lucene reindex of every available cluster member, and returns their ids. Each member starts it at its next scan of the queue.")
    @GraphQLRequiresPermission(ClusterLuceneReindexQuery.PERMISSION)
    public List<String> reindexAllNodes(
            @GraphQLName("checkConsistency") @GraphQLDescription("Also run a repository consistency check after each reindex. Off by default, because it can take much longer than the reindex.") Boolean checkConsistency) {
        requireServerAdministrator();
        requireClusterNodeIds();
        try {
            return reindexManager.reindexFull(Boolean.TRUE.equals(checkConsistency));
        } catch (RepositoryException ex) {
            logger.error("Cannot queue the reindex of every node", ex);
            throw new ReindexGqlException(Code.QUEUE_FAILED);
        }
    }

    /** A reindex is heavy: the permission of the page is not enough, the user must administrate the server. */
    private void requireServerAdministrator() {
        final JahiaUser user = currentUser.get();
        if (user == null || !isServerAdministrator.test(user)) {
            logger.warn("Refused a cluster reindex request of user {}", user != null ? user.getUsername() : "anonymous");
            throw new ReindexGqlException(Code.ACCESS_DENIED);
        }
    }

    private List<String> requireClusterNodeIds() {
        if (!ClusterLuceneReindexQuery.requireManager(reindexManager).isCluster()) {
            throw new ReindexGqlException(Code.NOT_A_CLUSTER);
        }
        return ClusterLuceneReindexQuery.requireNodeIds(reindexManager);
    }
}
