package org.jahia.modules.lucenereindex.graphql;

import org.jahia.modules.graphql.provider.dxm.DXGraphQLProvider;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.content.JCRSessionFactory;
import org.jahia.services.usermanager.JahiaGroupManagerService;
import org.jahia.services.usermanager.JahiaUser;

import graphql.annotations.annotationTypes.GraphQLDescription;
import graphql.annotations.annotationTypes.GraphQLField;
import graphql.annotations.annotationTypes.GraphQLName;
import graphql.annotations.annotationTypes.GraphQLTypeExtension;

@GraphQLTypeExtension(DXGraphQLProvider.Mutation.class)
@GraphQLDescription("Cluster Lucene reindex mutations")
public class ClusterLuceneReindexMutationExtension {

    private ClusterLuceneReindexMutationExtension() {
    }

    @GraphQLField
    @GraphQLName("clusterLuceneReindex")
    @GraphQLDescription("Cluster Lucene reindex mutation namespace")
    public static ClusterLuceneReindexMutation clusterLuceneReindex() {
        return new ClusterLuceneReindexMutation(BundleUtils.getOsgiService(ReindexManager.class, null),
                () -> JCRSessionFactory.getInstance().getCurrentUser(),
                user -> isServerAdministrator(user, JahiaGroupManagerService.getInstance()));
    }

    /**
     * Whether the user is root or a member of the server administrators group. It does not call
     * {@link JahiaUser#isAdminMember(int)}, because the user of a session always throws there
     * ("Site id not supported, use sitekey").
     */
    static boolean isServerAdministrator(JahiaUser user, JahiaGroupManagerService groups) {
        return user.isRoot() || groups.isMember(user.getUsername(), user.getRealm(),
                JahiaGroupManagerService.ADMINISTRATORS_GROUPNAME, null);
    }
}
