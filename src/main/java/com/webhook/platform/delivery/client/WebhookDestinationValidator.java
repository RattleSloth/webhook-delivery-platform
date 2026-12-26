package com.webhook.platform.delivery.client;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class WebhookDestinationValidator {

    public URI validate(String targetUrl) {

        final URI uri;

        try {
            uri = new URI(targetUrl).normalize();
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("Invalid webhook URL");
        }

        String scheme = uri.getScheme();

        if (scheme == null ||
                (!scheme.equalsIgnoreCase("http") &&
                 !scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException(
                    "Only HTTP and HTTPS URLs are allowed");
        }

        String hostname = uri.getHost();

        if (hostname == null || hostname.isBlank()) {
            throw new IllegalArgumentException(
                    "Webhook URL must contain a valid host");
        }

        if (uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException(
                    "Credentials and URL fragments are not allowed");
        }

        hostname = hostname.toLowerCase(Locale.ROOT);

        if (hostname.equals("localhost") ||
                hostname.endsWith(".localhost") ||
                hostname.endsWith(".local")) {
            throw new IllegalArgumentException(
                    "Local destinations are not allowed");
        }

        validateResolvedAddresses(hostname);

        return uri;
    }

    private void validateResolvedAddresses(String hostname) {

        try {
            InetAddress[] addresses = InetAddress.getAllByName(hostname);

            if (addresses.length == 0) {
                throw new IllegalArgumentException(
                        "Webhook hostname could not be resolved");
            }

            for (InetAddress address : addresses) {
                if (isUnsafeAddress(address)) {
                    throw new IllegalArgumentException(
                            "Webhook destination resolves to an unsafe IP address");
                }
            }

        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException(
                    "Webhook hostname could not be resolved");
        }
    }

    private boolean isUnsafeAddress(InetAddress address) {

        if (address.isAnyLocalAddress() ||
                address.isLoopbackAddress() ||
                address.isLinkLocalAddress() ||
                address.isSiteLocalAddress() ||
                address.isMulticastAddress()) {
            return true;
        }

        if (address instanceof Inet4Address) {
            return isUnsafeIpv4(address.getAddress());
        }

        if (address instanceof Inet6Address) {
            return isUnsafeIpv6(address.getAddress());
        }

        return true;
    }

    private boolean isUnsafeIpv4(byte[] bytes) {

        int a = Byte.toUnsignedInt(bytes[0]);
        int b = Byte.toUnsignedInt(bytes[1]);
        int c = Byte.toUnsignedInt(bytes[2]);

        return a == 0
                || a == 100 && b >= 64 && b <= 127
                || a == 192 && b == 0
                || a == 192 && b == 0 && c == 2
                || a == 192 && b == 88 && c == 99
                || a == 192 && b == 168
                || a == 198 && (b == 18 || b == 19)
                || a == 198 && b == 51 && c == 100
                || a == 203 && b == 0 && c == 113
                || a >= 224;
    }

    private boolean isUnsafeIpv6(byte[] bytes) {

        // Only allow global unicast IPv6 space (2000::/3).
        int firstByte = Byte.toUnsignedInt(bytes[0]);

        boolean isGlobalUnicast =
                firstByte >= 0x20 && firstByte <= 0x3F;

        if (!isGlobalUnicast) {
            return true;
        }

        // Reject the IPv6 documentation range 2001:db8::/32.
        return firstByte == 0x20
                && Byte.toUnsignedInt(bytes[1]) == 0x01
                && Byte.toUnsignedInt(bytes[2]) == 0x0D
                && Byte.toUnsignedInt(bytes[3]) == 0xB8;
    }
}