package dnsfilter.android.tests;

import org.junit.Test;

import dnsfilter.DNSFilterManager;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;

public class AdBlockHostParserTest {

    @Test
    public void testAdBlockAndHostsParsing() throws Exception {
        assertArrayEquals(new String[]{"127.0.0.1", "ads.example.com"},
                DNSFilterManager.parseHostLine("||ads.example.com^"));
        assertArrayEquals(new String[]{"0.0.0.0", "tracker.example.com"},
                DNSFilterManager.parseHostLine("0.0.0.0 tracker.example.com"));
        assertArrayEquals(new String[]{"127.0.0.1", "plain.example.com"},
                DNSFilterManager.parseHostLine("plain.example.com"));

        assertNull(DNSFilterManager.parseHostLine("[Adblock Plus 2.0]"));
        assertNull(DNSFilterManager.parseHostLine("! Comment line"));
        assertNull(DNSFilterManager.parseHostLine("@@||whitelist.example.com^"));
        assertNull(DNSFilterManager.parseHostLine("example.com##.ad-banner"));
        assertNull(DNSFilterManager.parseHostLine("||example.com^$third-party"));
        assertNull(DNSFilterManager.parseHostLine("||example.com/ads.js"));
    }
}
