package org.jahia.modules.lucenereindex.graphql;

import java.util.Collections;

import org.jahia.modules.graphql.provider.dxm.BaseGqlClientException;

import graphql.ErrorType;

/**
 * The reasons for refusing a call. The caller can read them: the {@code code} extension of the error is the name of the
 * constant and is stable, so that the administration page can show the message in the language of the user.
 */
enum ReindexError {

    SERVICE_UNAVAILABLE("The reindex service is not available"),
    ACCESS_DENIED("Only a server administrator can start a reindex"),
    NOT_A_CLUSTER("This server is not part of a cluster"),
    NODES_UNAVAILABLE("The members of the cluster cannot be read"),
    UNKNOWN_NODE("This node is not a member of the cluster"),
    QUEUE_FAILED("The reindex request could not be stored for every node, see the server log");

    private final String message;

    ReindexError(String message) {
        this.message = message;
    }

    BaseGqlClientException toException() {
        return new BaseGqlClientException(message, null, ErrorType.DataFetchingException, Collections.singletonMap("code", name()));
    }
}
