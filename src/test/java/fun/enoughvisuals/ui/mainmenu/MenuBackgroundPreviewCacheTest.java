package fun.enoughvisuals.ui.mainmenu;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MenuBackgroundPreviewCacheTest {
    @Test
    void acceptsOnlySuccessfulNonEmptyResponsesWithinTheByteLimit() {
        assertTrue(MenuBackgroundPreviewCache.isAcceptedResponse(200, 1));
        assertTrue(MenuBackgroundPreviewCache.isAcceptedResponse(206, MenuBackgroundPreviewCache.MAX_BYTES));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(199, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(300, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(404, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(200, 0));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(200, MenuBackgroundPreviewCache.MAX_BYTES + 1));
    }

    @Test
    void acceptsAStreamingBodyAtTheExactByteLimit() {
        var subscriber = MenuBackgroundPreviewCache.newPreviewBodySubscriber();
        var subscription = new RecordingSubscription();
        ByteBuffer chunk = ByteBuffer.wrap(new byte[MenuBackgroundPreviewCache.MAX_BYTES]);
        subscriber.onSubscribe(subscription);

        subscriber.onNext(List.of(chunk));
        subscriber.onComplete();

        assertEquals(2, subscription.requestCalls);
        assertEquals(MenuBackgroundPreviewCache.MAX_BYTES, subscriber.getBody().toCompletableFuture().join().length);
        assertFalse(subscription.cancelled);
    }

    @Test
    void cancelsAStreamingBodyAfterOneByteBeyondTheByteLimit() {
        var subscriber = MenuBackgroundPreviewCache.newPreviewBodySubscriber();
        var subscription = new RecordingSubscription();
        ByteBuffer chunk = ByteBuffer.wrap(new byte[MenuBackgroundPreviewCache.MAX_BYTES + 64]);
        subscriber.onSubscribe(subscription);

        subscriber.onNext(List.of(chunk));

        assertTrue(subscription.cancelled);
        assertEquals(1, subscription.requestCalls);
        assertEquals(MenuBackgroundPreviewCache.MAX_BYTES + 1, chunk.position());
        assertThrows(CompletionException.class, () -> subscriber.getBody().toCompletableFuture().join());
    }

    private static final class RecordingSubscription implements Flow.Subscription {
        private int requestCalls;
        private boolean cancelled;

        @Override
        public void request(long count) {
            requestCalls++;
        }

        @Override
        public void cancel() {
            cancelled = true;
        }
    }
}
