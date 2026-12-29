import {gql} from '@apollo/client';

export const GET_CLUSTER = gql`
    query ClusterLuceneReindexCluster {
        clusterLuceneReindex {
            isCluster
            nodes {
                id
            }
        }
    }
`;

export const REINDEX_NODE = gql`
    mutation ClusterLuceneReindexNode($nodeId: String!, $checkConsistency: Boolean) {
        clusterLuceneReindex {
            reindexNode(nodeId: $nodeId, checkConsistency: $checkConsistency)
        }
    }
`;

export const REINDEX_ALL_NODES = gql`
    mutation ClusterLuceneReindexAllNodes($checkConsistency: Boolean) {
        clusterLuceneReindex {
            reindexAllNodes(checkConsistency: $checkConsistency)
        }
    }
`;
