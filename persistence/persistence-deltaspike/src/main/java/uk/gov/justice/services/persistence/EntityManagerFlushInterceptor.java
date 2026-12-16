package uk.gov.justice.services.persistence;

import static javax.transaction.Status.STATUS_ACTIVE;

import uk.gov.justice.services.core.interceptor.Interceptor;
import uk.gov.justice.services.core.interceptor.InterceptorChain;
import uk.gov.justice.services.core.interceptor.InterceptorContext;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.SystemException;
import javax.transaction.UserTransaction;

/**
 * Flushes the event listener's EntityManager after each event, then clears it.
 *
 * The EntityManager is request scoped, so one JMS delivery uses the same persistence context for its own event and
 * for every event it then drains from the stream buffer, each in its own transaction. Another delivery can process
 * events of the same stream in between. Without the clear, a later handler in this delivery would be given the
 * entities cached for an earlier event, without reading them again, and would write the whole row back over the other
 * delivery's changes. The clear makes every event read the viewstore afresh.
 */
public class EntityManagerFlushInterceptor implements Interceptor {

    @Inject
    private EntityManager entityManager;

    @Inject
    private UserTransaction userTransaction;

    @Override
    public InterceptorContext process(final InterceptorContext interceptorContext, final InterceptorChain interceptorChain) {
        try {
            return interceptorChain.processNext(interceptorContext);
        } finally {
            flushAndClearEntityManager();
        }
    }

    private void flushAndClearEntityManager() {
        try {
            flushEntityManagerIfTheTransactionIsActive();
        } finally {
            entityManager.clear();
        }
    }

    private void flushEntityManagerIfTheTransactionIsActive() {
        try {
            if (userTransaction.getStatus() == STATUS_ACTIVE) {
                entityManager.flush();
            }
        } catch (final SystemException e) {
            throw new EntityManagerFlushException("Failed to get status of UserTransaction", e);
        }
    }
}
