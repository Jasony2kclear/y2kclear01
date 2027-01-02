package com.jason.system.service;

import java.io.IOException;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow.Subscription;

/** 先核对当前批次的体积，再交给 JDK 收集响应体。 */
final class LimitedBodySubscriber implements BodySubscriber<byte[]>
{
    private final BodySubscriber<byte[]> delegate = BodySubscribers.ofByteArray();
    private Subscription subscription;
    private int remaining;

    LimitedBodySubscriber(int limit)
    {
        remaining = limit;
    }

    @Override
    public CompletionStage<byte[]> getBody()
    {
        return delegate.getBody();
    }

    @Override
    public void onSubscribe(Subscription subscription)
    {
        this.subscription = subscription;
        delegate.onSubscribe(subscription);
    }

    @Override
    public void onNext(List<ByteBuffer> buffers)
    {
        for (ByteBuffer buffer : buffers)
        {
            if (buffer.remaining() > remaining)
            {
                subscription.cancel();
                onError(new IOException("科技简报响应超过大小限制"));
                return;
            }
            remaining -= buffer.remaining();
        }
        delegate.onNext(buffers);
    }

    @Override
    public void onError(Throwable error)
    {
        delegate.onError(error);
    }

    @Override
    public void onComplete()
    {
        delegate.onComplete();
    }
}
