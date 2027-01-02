package com.jason.system.service;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.jason.system.domain.TechBrief;
import com.jason.system.mapper.TechBriefMapper;

@Service
@EnableScheduling
public class TechBriefService
{
    private static final Logger log = LoggerFactory.getLogger(TechBriefService.class);
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final TechBriefMapper mapper;

    public TechBriefService(TechBriefMapper mapper)
    {
        this.mapper = mapper;
    }

    public List<TechBrief> daily(LocalDate day)
    {
        return mapper.daily(day);
    }

    @Scheduled(initialDelay = 5000, fixedDelay = 3600000)
    public void collect()
    {
        for (BriefFeed feed : BriefFeed.values())
        {
            try
            {
                var request = HttpRequest.newBuilder(feed.uri).timeout(Duration.ofSeconds(20)).build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
                if (response.statusCode() != 200 || response.body().length > 4000000)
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
}
