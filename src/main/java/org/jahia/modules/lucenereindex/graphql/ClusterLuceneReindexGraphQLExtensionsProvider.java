package org.jahia.modules.lucenereindex.graphql;

import org.jahia.modules.graphql.provider.dxm.DXGraphQLExtensionsProvider;
import org.osgi.service.component.annotations.Component;

/** Registers the GraphQL extensions of this package. */
@Component(immediate = true)
public class ClusterLuceneReindexGraphQLExtensionsProvider implements DXGraphQLExtensionsProvider {
}
