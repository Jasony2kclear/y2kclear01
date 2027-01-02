package com.jason.system.service;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BriefFeedTest
{
    @Test
    void filtersInvalidItemsAndUsesShanghaiDate() throws Exception
    {
        String item = """
            <item><title><![CDATA[案例 & 提醒]]></title>
            <link>https://www.bleepingcomputer.com/news/security/example/</link>
            <pubDate>Thu, 31 Dec 2026 19:22:25 +0000</pubDate></item>
            """;
        String feed = "<rss><channel>" + item.replace("2026", "bad") + item.replace("security", "other")
                + item.replace("https://", "javascript:") + item + "</channel></rss>";
        var rows = BriefFeed.CASES.parse(feed.getBytes(StandardCharsets.UTF_8));
        assertEquals(1, rows.size());
        assertEquals("2027-01-01T03:22:25", rows.get(0).publishedAt().toString());
        assertEquals("案例 & 提醒", rows.get(0).title());
    }
}
