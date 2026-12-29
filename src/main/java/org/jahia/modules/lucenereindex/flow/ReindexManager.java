package org.jahia.modules.lucenereindex.flow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.jcr.RepositoryException;

import org.apache.commons.lang.reflect.MethodUtils;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.content.JCRCallback;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionWrapper;
import org.jahia.services.content.JCRTemplate;
import org.jahia.settings.SettingsBean;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component(service = ReindexManager.class)
public class ReindexManager {

    private static final Logger logger = LoggerFactory.getLogger(ReindexManager.class);

    private static final String CLUSTER_MANAGER_CLASS = "org.apache.karaf.cellar.core.ClusterManager";
    private static final String CELLAR_UNAVAILABLE =
            "Karaf Cellar ClusterManager is not available - is the cluster bundle started?";
    private static final String PROP_NODE_ID = "nodeId";
    private static final String PROP_CHECK_CONSISTENCY = "checkConsistency";
    private static final String REINDEX_ADMIN_PATH = "/settings/reindexAdmin";
    private static final String NODE_TYPE_TO_REINDEX = "jnt:nodeToReindex";

    public boolean isCluster() {
        return SettingsBean.getInstance().isClusterActivated();
    }

    private Object getClusterManager() {
        return BundleUtils.getOsgiService(CLUSTER_MANAGER_CLASS, null);
    }

    public Object getLocalClusterNode() {
        Object clusterManager = getClusterManager();
        if (clusterManager == null) {
            logger.warn(CELLAR_UNAVAILABLE);
            return null;
        }
        try {
            return MethodUtils.invokeExactMethod(clusterManager, "getNode", null);
        } catch (ReflectiveOperationException ex) {
            logger.error("Unable to resolve the local cluster node", ex);
        }
        return null;
    }

    /** Returns the cluster members. The set is empty when they cannot be read. */
    @SuppressWarnings("unchecked")
    public Set<Object> getClusterNodes() {
        Object clusterManager = getClusterManager();
        if (clusterManager == null) {
            logger.warn(CELLAR_UNAVAILABLE);
            return Collections.emptySet();
        }
        try {
            Object result = MethodUtils.invokeExactMethod(clusterManager, "listNodes", null);
            return (result instanceof Set) ? (Set<Object>) result : Collections.emptySet();
        } catch (ReflectiveOperationException ex) {
            logger.error("Unable to list cluster nodes", ex);
        }
        return Collections.emptySet();
    }

    public String getLocalClusterId() {
        return getClusterId(getLocalClusterNode());
    }

    private String getClusterId(Object clusterNode) {
        if (clusterNode == null) {
            return null;
        }
        try {
            return (String) MethodUtils.invokeExactMethod(clusterNode, "getId", null);
        } catch (ReflectiveOperationException ex) {
            logger.error("Unable to resolve the cluster node id", ex);
        }
        return null;
    }

    /**
     * Returns the ids of the cluster members, sorted. The list is empty when the members cannot be
     * read, because a running cluster always has at least its local member.
     */
    public List<String> getClusterNodeIds() {
        final List<String> ids = new ArrayList<>();
        for (Object clusterNode : getClusterNodes()) {
            final String id = getClusterId(clusterNode);
            if (id == null) {
                logger.warn("Skipping a cluster member whose id could not be resolved");
            } else {
                ids.add(id);
            }
        }
        Collections.sort(ids);
        return ids;
    }

    /**
     * Queues a re-index of one cluster member.
     *
     * @param nodeId           the cluster member id
     * @param checkConsistency {@code true} to run a repository consistency check after the
     *                         re-index; it can take much longer than the re-index itself
     * @throws RepositoryException if the request cannot be stored in the queue
     */
    public void putNodeForReindex(final String nodeId, final boolean checkConsistency) throws RepositoryException {
        logger.info("Add Node {} to reindexation (consistency check: {})", nodeId, checkConsistency);
        JCRTemplate.getInstance().doExecuteWithSystemSession((JCRCallback<Object>) session -> {
            addNodeForReindexIfAbsent(session, nodeId, checkConsistency);
            return null;
        });
    }

    /**
     * Queues a re-index of every available cluster member. A member that cannot be queued does not
     * stop the others.
     *
     * @param checkConsistency {@code true} to run a repository consistency check after each
     *                         re-index; it can take much longer than the re-index itself
     * @return the ids of the queued members
     * @throws RepositoryException if at least one member could not be queued
     */
    public List<String> reindexFull(final boolean checkConsistency) throws RepositoryException {
        logger.info("Reindex all available cluster members (consistency check: {})", checkConsistency);
        final List<String> queued = new ArrayList<>();
        final List<String> failed = new ArrayList<>();
        for (String nodeId : getClusterNodeIds()) {
            try {
                putNodeForReindex(nodeId, checkConsistency);
                queued.add(nodeId);
            } catch (RepositoryException ex) {
                logger.error("Cannot add node {} to reindex list", nodeId, ex);
                failed.add(nodeId);
            }
        }
        if (!failed.isEmpty()) {
            throw new RepositoryException("Cannot queue the reindex of " + failed);
        }
        return queued;
    }

    /**
     * Adds a reindex queue entry for the given cluster node id, unless one already exists.
     * When an entry exists and a consistency check is requested, the check is turned on for
     * that entry, so the request is not lost. A request without a check never turns it off.
     * Package-private so the dedup logic can be unit-tested with a mocked JCR session.
     */
    void addNodeForReindexIfAbsent(JCRSessionWrapper session, String nodeId, boolean checkConsistency)
            throws RepositoryException {
        JCRNodeWrapper admin = session.getNode(REINDEX_ADMIN_PATH);
        for (JCRNodeWrapper node : admin.getNodes()) {
            if (node.getProperty(PROP_NODE_ID).getString().equals(nodeId)) {
                logger.info("Node already in list to reindex");
                if (checkConsistency) {
                    node.setProperty(PROP_CHECK_CONSISTENCY, true);
                    node.saveSession();
                    logger.info("Consistency check turned on for the queued reindex of node {}", nodeId);
                }
                return;
            }
        }
        // A UUID suffix avoids the name collision that System.currentTimeMillis()
        // could cause when two requests are queued within the same millisecond.
        JCRNodeWrapper indexNode = admin.addNode("reindex-" + UUID.randomUUID(), NODE_TYPE_TO_REINDEX);
        indexNode.setProperty(PROP_NODE_ID, nodeId);
        indexNode.setProperty(PROP_CHECK_CONSISTENCY, checkConsistency);
        indexNode.saveSession();
    }
}
