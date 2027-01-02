package com.jason.system.service;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.jason.system.domain.TechBrief;
import com.jason.system.mapper.TechBriefMapper;

@Service
@EnableConfigurationProperties(BriefProperties.class)
@EnableScheduling
public class TechBriefService
{
    private static final Logger log = LoggerFactory.getLogger(TechBriefService.class);
    private final HttpClient client;
    private final BriefProperties properties;
    private final TechBriefMapper mapper;

    public TechBriefService(TechBriefMapper mapper, BriefProperties properties)
    {
        this.mapper = mapper;
        this.properties = properties;
        this.client = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
    }

    public List<TechBrief> daily(LocalDate day)
    {
        return mapper.daily(day);
    }

    @Scheduled(initialDelayString = "${jason.brief.initial-delay}", fixedDelayString = "${jason.brief.fixed-delay}")
    public void collect()
    {
        if (!properties.enabled())
        {
            return;
        }
        for (BriefFeed feed : BriefFeed.values())
        {
            try
            {
                var request = HttpRequest.newBuilder(properties.feeds().get(feed)).timeout(properties.timeout()).build();
                var response = fetch(request);
                if (response.statusCode() != 200)
                {
                    log.warn("科技简报 {} 响应异常 HTTP {}，{} 字节", feed.source, response.statusCode(), response.body().length);
                    continue;
                }
                var items = feed.parse(response.body());
                if (items.isEmpty())
                {
                    log.warn("科技简报 {} 无有效条目", feed.source);
                    continue;
                }
                mapper.save(items);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return;
            }
            catch (Exception e)
            {
                log.warn("科技简报采集失败 {}", feed.source, e);
            }
        }
    }

    // 限制整个下载时间，包括服务器已返回响应头后停滞的情况。
    HttpResponse<byte[]> fetch(HttpRequest request) throws Exception
    {
        var pending = client.sendAsync(request, info -> new LimitedBodySubscriber(properties.maxSize()));
        try
        {
            return pending.get(properties.timeout().toMillis(), TimeUnit.MILLISECONDS);
        }
        finally
        {
            pending.cancel(true);
        }
    }
}
