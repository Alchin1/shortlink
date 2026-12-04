package com.alchin.shortlink.safety;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.config.AppProperties;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates destination URLs before they are stored. Rejects malformed and non-HTTP(S) URLs,
 * credentials embedded in URLs (a common phishing trick), private/loopback hosts, links back to
 * Shortlink itself (redirect loops), other URL shorteners (chain obfuscation), configured blocked
 * domains, and, when configured, URLs flagged by Google Safe Browsing.
 */
@Service
public class UrlSafetyService {
    public static final int MAX_URL_LENGTH = 2048;

    private static final Set<String> SHORTENER_DOMAINS = Set.of(
            "bit.ly", "bitly.com", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "v.gd", "buff.ly",
            "cutt.ly", "rebrand.ly", "shorturl.at", "tiny.cc", "rb.gy", "t.ly", "s.id", "lnkd.in");
    private static final Set<String> LOCAL_SUFFIXES = Set.of(
            "localhost", "local", "internal", "intranet", "lan", "home.arpa", "localdomain", "invalid", "onion");
    private static final Pattern IPV4 = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final Pattern NUMERIC = Pattern.compile("^\\d+$");

    private final List<String> blockedDomains;
    private final String configuredBaseUrl;
    private final SafeBrowsingClient safeBrowsing;

    public UrlSafetyService(AppProperties properties, SafeBrowsingClient safeBrowsing) {
        this.blockedDomains = properties.safety().blockedDomains().stream()
                .map(d -> d.trim().toLowerCase(Locale.ROOT))
                .filter(d -> !d.isEmpty())
                .toList();
        this.configuredBaseUrl = properties.baseUrl();
        this.safeBrowsing = safeBrowsing;
    }

    /**
     * @param raw         the URL entered by the user
     * @param serviceHost the host this request was served on (to prevent links to Shortlink itself)
     * @return the trimmed URL, ready to store
     */
    public String validate(String raw, String serviceHost) {
        if (raw == null || raw.isBlank()) throw ApiException.badRequest("Please enter a URL.");
        String url = raw.trim();
        if (url.length() > MAX_URL_LENGTH) {
            throw ApiException.badRequest("URLs can be at most " + MAX_URL_LENGTH + " characters.");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw ApiException.badRequest("Please enter a valid URL, for example https://example.com/page.");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw ApiException.badRequest("Only http:// and https:// URLs can be shortened.");
        }
        if (uri.getRawUserInfo() != null) {
            throw ApiException.badRequest("URLs containing a username or password are not allowed.");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw ApiException.badRequest("Please enter a valid URL with a domain name.");
        }
        host = host.toLowerCase(Locale.ROOT);
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);

        checkHost(host);

        if (isSameHost(host, serviceHost) || isSameHost(host, hostOf(configuredBaseUrl))) {
            throw ApiException.badRequest("This is already a Shortlink URL.");
        }
        if (matchesDomain(host, SHORTENER_DOMAINS)) {
            throw ApiException.badRequest("Links from other URL shorteners can't be shortened. Please use the final destination URL.");
        }
        if (matchesDomain(host, blockedDomains)) {
            throw ApiException.badRequest("This domain has been blocked for abuse.");
        }
        if (safeBrowsing.isFlagged(url)) {
            throw ApiException.badRequest("This URL has been flagged as unsafe by Google Safe Browsing.");
        }
        return url;
    }

    private void checkHost(String host) {
        if (host.startsWith("[") || IPV4.matcher(host).matches()) {
            checkIpLiteral(host.replace("[", "").replace("]", ""));
            return;
        }
        if (matchesDomain(host, LOCAL_SUFFIXES)) {
            throw ApiException.badRequest("Links to local or private network addresses are not allowed.");
        }
        int dot = host.lastIndexOf('.');
        if (dot <= 0 || dot == host.length() - 1) {
            throw ApiException.badRequest("Please enter a valid URL with a domain name.");
        }
        if (NUMERIC.matcher(host.substring(dot + 1)).matches()) {
            // e.g. 0x7f.0.0.1 or other obfuscated IP forms
            throw ApiException.badRequest("Please enter a valid URL with a domain name.");
        }
    }

    private static void checkIpLiteral(String literal) {
        InetAddress address;
        try {
            address = InetAddress.getByName(literal); // literal: no DNS lookup is performed
        } catch (UnknownHostException e) {
            throw ApiException.badRequest("Please enter a valid URL.");
        }
        byte[] b = address.getAddress();
        boolean cgnat = b.length == 4 && (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64;
        boolean thisNetwork = b.length == 4 && b[0] == 0;
        boolean uniqueLocalV6 = b.length == 16 && (b[0] & 0xfe) == 0xfc;
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress() || cgnat || thisNetwork || uniqueLocalV6) {
            throw ApiException.badRequest("Links to local or private network addresses are not allowed.");
        }
    }

    static boolean matchesDomain(String host, Iterable<String> domains) {
        for (String domain : domains) {
            if (host.equals(domain) || host.endsWith("." + domain)) return true;
        }
        return false;
    }

    private static boolean isSameHost(String host, String other) {
        if (other == null || other.isBlank()) return false;
        String o = other.toLowerCase(Locale.ROOT);
        int colon = o.lastIndexOf(':');
        if (colon > 0 && !o.endsWith("]")) o = o.substring(0, colon);
        return host.equals(o) || host.equals("www." + o) || o.equals("www." + host);
    }

    private static String hostOf(String url) {
        if (url == null || url.isBlank()) return null;
        try {
            return new URI(url.trim()).getHost();
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
