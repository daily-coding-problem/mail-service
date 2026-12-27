package com.dcp.mail_service.v1.services;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;

/**
 * The headers that let a mail app show its own unsubscribe button (RFC 8058). The address is the one of the link that
 * the email-service marks rel="unsubscribe", so the button and the link always do the same.
 */
final class UnsubscribeHeaders {
	private UnsubscribeHeaders() {}

	static Map<String, String> from(String html) {
		// The footer's link is the last one; the problem's text above it comes from outside
		Element link = html == null ? null : Jsoup.parse(html).select("a[rel=unsubscribe]").last();

		if (link == null || !isHttps(link.attr("href"))) {
			return Map.of();
		}

		return Map.of(
			"List-Unsubscribe", "<" + link.attr("href") + ">",
			"List-Unsubscribe-Post", "List-Unsubscribe=One-Click");
	}

	// Mail apps accept only https here. An address that parses has no line break or ">", so it cannot add a header
	private static boolean isHttps(String address) {
		try {
			URI uri = new URI(address);
			return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
		} catch (URISyntaxException e) {
			return false;
		}
	}
}
