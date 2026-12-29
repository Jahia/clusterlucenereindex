package org.jahia.modules.lucenereindex.graphql;

import org.jahia.modules.graphql.provider.dxm.DXGraphQLProvider;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.content.JCRSessionFactory;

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
                () -> JCRSessionFactory.getInstance().getCurrentUser());
    }
}
