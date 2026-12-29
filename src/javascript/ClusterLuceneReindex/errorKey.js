/** The codes that the server puts in the extensions of its errors (ReindexGqlException.Code). */
const KNOWN_CODES = ['SERVICE_UNAVAILABLE', 'ACCESS_DENIED', 'NOT_A_CLUSTER', 'NODES_UNAVAILABLE', 'UNKNOWN_NODE', 'QUEUE_FAILED'];

/** Returns the translation key of a GraphQL error, or the given one when the error has no known code. */
export const errorKey = (error, fallback) => {
    const code = error?.graphQLErrors?.[0]?.extensions?.code;
    return KNOWN_CODES.includes(code) ? `error.${code}` : fallback;
};
