package com.jason.system.service;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import com.jason.system.domain.TechBrief;

enum BriefFeed
{
    NEWS("IT之家", "https://www.ithome.com/rss/", "https://www.ithome.com/"),
    CASES("BleepingComputer", "https://www.bleepingcomputer.com/feed/", "https://www.bleepingcomputer.com/news/security/"),
    TIPS("Ubuntu", "https://ubuntu.com/security/notices/rss.xml", "https://ubuntu.com/security/notices/");

    static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    final String source;
    final URI uri;
    private final String prefix;

    BriefFeed(String source, String url, String prefix)
    {
        this.source = source;
        this.uri = URI.create(url);
        this.prefix = prefix;
    }

    List<TechBrief> parse(byte[] xml) throws Exception
    {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        var doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        NodeList items = doc.getElementsByTagName("item");
        List<TechBrief> result = new ArrayList<>();
        for (int i = 0; i < items.getLength(); i++)
        {
            Element item = (Element) items.item(i);
            String title = field(item, "title");
            String link = field(item, "link");
            if (title.isBlank() || title.length() > 512 || !link.startsWith(prefix))
            {
                continue;
            }
            try
            {
                String url = URI.create(link).toASCIIString();
                var date = ZonedDateTime.parse(field(item, "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME);
                if (url.length() <= 700)
                {
                    result.add(new TechBrief(url, name(), title, source, date.withZoneSameInstant(ZONE).toLocalDateTime()));
                }
            }
            catch (IllegalArgumentException | java.time.DateTimeException ignored)
            {
                // 单条链接或日期格式错误不影响其余条目。
            }
        }
        return result;
    }

    private String field(Element item, String tag)
    {
        var node = item.getElementsByTagName(tag).item(0);
        return node == null ? "" : node.getTextContent().strip();
    }
}
