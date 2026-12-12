package io.github.lengsukq.opaldesk.extensions.ipv6;

import io.github.lengsukq.opaldesk.daemon.plugin.sdk.Ipv6Extension;
import io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings;
import java.util.List;
import java.util.Map;
import io.github.lengsukq.opaldesk.daemon.stream.PublicIpv6Policy;
import io.github.lengsukq.opaldesk.daemon.stream.NetworkInterfaceClassifier;
import java.net.*;
import java.util.Enumeration;

public final class Ipv6ExtensionImpl implements Ipv6Extension {
    public int apiVersion() { return 1; }
    @Override public io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings settings() {
        return new io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings(java.util.List.of(
            new io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Option("public_access",
                io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Kind.HOST_PANEL,
                "Public access & pairing", "Public access & pairing",
                "Public access, endpoint and pairing QR", "Public access, endpoint and pairing QR"),
            new io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Option("ddns",
                io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Kind.HOST_PANEL,
                "Dynamic DNS", "Dynamic DNS",
                "Update DNS when the public IPv6 address changes", "Update DNS when the public IPv6 address changes"),
            new PluginSettings.Option("security", PluginSettings.Kind.SECTION,
                "Connection limits", "Connection limits",
                "Applies next time public access starts", "Applies next time public access starts"),
            new PluginSettings.Option("pending_limit", PluginSettings.Kind.SELECT,
                "Pending pairing limit", "Pending pairing limit",
                "Limit unauthenticated public connections", "Limit unauthenticated public connections",
                "4", List.of(new PluginSettings.Choice("1","1","1"), new PluginSettings.Choice("2","2","2"),
                    new PluginSettings.Choice("3","3","3"), new PluginSettings.Choice("4","4","4")),0,0,0),
            new PluginSettings.Option("invite_minutes", PluginSettings.Kind.SLIDER,
                "Pairing QR lifetime (minutes)", "Pairing QR lifetime (minutes)",
                "Shorten invitation lifetime within host security limits", "Shorten invitation lifetime within host security limits",
                "5", List.of(),1,5,1),
            new PluginSettings.Option("reset_settings", PluginSettings.Kind.ACTION,
                "Reset plugin settings", "Reset plugin settings",
                "Keeps pairing trust and DDNS credentials", "Keeps pairing trust and DDNS credentials")));
    }
    public int[] limits() { return new int[]{4, 8, 15000, 70000, 300000}; }
    @Override public int[] limits(Map<String, String> values) {
        int[] result = limits();
        result[0] = Integer.parseInt(values.getOrDefault("pending_limit", "4"));
        result[4] = Integer.parseInt(values.getOrDefault("invite_minutes", "5")) * 60000;
        return result;
    }
    public String detectAddress() {
        String fallback = "";
        try {
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            while (nics != null && nics.hasMoreElements()) {
                NetworkInterface nic = nics.nextElement();
                if (!nic.isUp() || nic.isLoopback() || NetworkInterfaceClassifier.isIgnoredInterface(nic.getName())) continue;
                String name = nic.getName();
                if (name.startsWith("tun") || name.startsWith("tap") || name.startsWith("ppp")) continue;
                Enumeration<InetAddress> addrs = nic.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (!PublicIpv6Policy.isGlobal(addr)) continue;
                    String host = addr.getHostAddress().split("%", 2)[0];
                    if (NetworkInterfaceClassifier.isWlanInterface(name)
                            || NetworkInterfaceClassifier.isEthernetOrUsbInterface(name)) return host;
                    if (fallback.isEmpty()) fallback = host;
                }
            }
        } catch (SocketException | SecurityException ignored) {}
        return fallback;
    }
}
