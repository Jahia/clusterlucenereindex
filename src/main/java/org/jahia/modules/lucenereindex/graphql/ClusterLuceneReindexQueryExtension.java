package org.jahia.modules.lucenereindex.graphql;

import org.jahia.modules.graphql.provider.dxm.DXGraphQLProvider;
import org.jahia.modules.lucenereindex.flow.ReindexManager;
import org.jahia.osgi.BundleUtils;

import graphql.annotations.annotationTypes.GraphQLDescription;
import graphql.annotations.annotationTypes.GraphQLField;
import graphql.annotations.annotationTypes.GraphQLName;
import graphql.annotations.annotationTypes.GraphQLTypeExtension;

@GraphQLTypeExtension(DXGraphQLProvider.Query.class)
@GraphQLDescription("Cluster Lucene reindex queries")
public class ClusterLuceneReindexQueryExtension {

    private ClusterLuceneReindexQueryExtension() {
    }

    @GraphQLField
    @GraphQLName("clusterLuceneReindex")
    @GraphQLDescription("Cluster Lucene reindex query namespace")
    public static ClusterLuceneReindexQuery clusterLuceneReindex() {
        return new ClusterLuceneReindexQuery(BundleUtils.getOsgiService(ReindexManager.class, null));
    }
}
