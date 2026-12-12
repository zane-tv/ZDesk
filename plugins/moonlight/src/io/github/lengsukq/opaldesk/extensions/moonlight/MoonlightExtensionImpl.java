package io.github.lengsukq.opaldesk.extensions.moonlight;

import io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightExtension;
import io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings;
import io.github.lengsukq.opaldesk.daemon.stream.gamestream.GameStreamStreamConfig;
import io.github.lengsukq.opaldesk.daemon.stream.gamestream.GameStreamRtspNegotiation.Backend;
import java.security.SecureRandom;
import java.util.function.LongSupplier;

public final class MoonlightExtensionImpl implements MoonlightExtension {
    public int apiVersion() { return 1; }
    @Override public io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings settings() {
        return new io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings(java.util.List.of(
            new io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Option("streaming",
                io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings.Kind.HOST_PANEL,
                "Streaming & pairing", "Streaming & pairing",
                "Streaming, connection status, PIN pairing and trusted clients", "Streaming, connection status, PIN pairing and trusted clients"),
            new PluginSettings.Option("show_diagnostics", PluginSettings.Kind.SWITCH,
                "Show detailed streaming statistics", "Show detailed streaming statistics",
                "Show encoder, frame rate and audio diagnostics in settings", "Show encoder, frame rate and audio diagnostics in settings",
                "true", java.util.List.of(),0,0,0),
            new PluginSettings.Option("reset_settings", PluginSettings.Kind.ACTION,
                "Reset plugin settings", "Reset plugin settings",
                "Keep trusted clients", "Keep trusted clients")));
    }
    @Override public io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightControlPlane controlPlane(java.net.Inet4Address address, int prefix,
            io.github.lengsukq.opaldesk.daemon.security.SelfSignedCertGenerator.ServerIdentity identity, java.io.File pins,
            io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightControlPlane.DesktopBackend desktop) throws Exception {
        return new ControlPlane(address,prefix,identity,pins,desktop);
    }
    @Override public JavaOpusEncoder createJavaOpus(int bitrate) throws Exception {
        return new JavaOpusFallback(bitrate);
    }
    @Override public io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightSession createSession(String fingerprint,
            io.github.lengsukq.opaldesk.daemon.stream.GameStreamDesktopResources desktop, android.content.Context context,
            java.net.Inet4Address bind, java.net.Inet4Address peer, byte[] key, int keyId,
            int audioBitrate, boolean splitAudio, java.util.function.Supplier<java.util.Collection<Integer>> audioUids,
            io.github.lengsukq.opaldesk.daemon.stream.GameStreamEncoderCapabilities capabilities,
            java.util.function.Consumer<io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightSession> ended) {
        return new GameStreamDesktopSession(fingerprint,desktop,context,bind,peer,key,keyId,audioBitrate,splitAudio,audioUids,capabilities,ended);
    }
    @Override public io.github.lengsukq.opaldesk.daemon.plugin.sdk.MoonlightDiscovery discovery(android.content.Context context, java.net.Inet4Address address) {
        return new LanDiscovery(context,address);
    }
    public GameStreamStreamConfig parse(String sdp, GameStreamStreamConfig.Limits limits) {
        return SdpParser.parse(sdp, limits);
    }
    public Session negotiate(String peer, GameStreamStreamConfig.Limits limits, Backend backend,
                             SecureRandom random, LongSupplier clock) {
        return new RtspSession(peer, limits, backend, random, clock);
    }
}
