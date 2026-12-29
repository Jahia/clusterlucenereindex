package org.jahia.modules.lucenereindex.graphql;

import graphql.annotations.annotationTypes.GraphQLDescription;
import graphql.annotations.annotationTypes.GraphQLField;
import graphql.annotations.annotationTypes.GraphQLName;
import graphql.annotations.annotationTypes.GraphQLNonNull;

@GraphQLName("ClusterLuceneReindexNode")
@GraphQLDescription("A member of the Jahia cluster")
public class GqlClusterNode {

    private final String id;

    public GqlClusterNode(String id) {
        this.id = id;
    }

    @GraphQLField
    @GraphQLNonNull
    @GraphQLName("id")
    @GraphQLDescription("Id of the cluster member")
    public String getId() {
        return id;
    }
}
