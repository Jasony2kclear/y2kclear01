package com.jason.system.service;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("jason.brief")
public record BriefProperties(boolean enabled, Duration connectTimeout, Duration timeout,
        int maxSize, Map<BriefFeed, URI> feeds)
{
    public BriefProperties
    {
        if (maxSize <= 0 || connectTimeout.toMillis() <= 0 || timeout.toMillis() <= 0)
        {
            throw new IllegalArgumentException("科技简报响应上限和超时时间必须为正数");
        }
        feeds = Map.copyOf(feeds);
        for (BriefFeed feed : BriefFeed.values())
        {
            URI uri = feeds.get(feed);
            if (uri == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null)
            {
                throw new IllegalArgumentException("科技简报缺少有效 HTTPS 地址 " + feed);
            }
        }
    }
}
