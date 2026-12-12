# ZDesk Official Plugins

Plugin sources live alongside ZDesk in this repository, but in official release mode they are compiled, downloaded, signature-verified, and loaded independently. Users do not need to install a second APK or compile anything on their phone.

Developers should read [Official Plugin Registration & Development Guide](REGISTRATION.md) first for SDK contracts, settings declarations, host panel registration, and steps to add new plugin IDs.

## Directory & Runtime Boundaries

- `plugins/moonlight/src/`: HTTP/HTTPS server, pairing and trust management, RTSP/SDP, mDNS advertisement, dedicated media sessions, A/V packetization and transport, input protocol, Concentus fallback encoder, and SDK entry point.
- `plugins/ipv6/src/`: Public IPv6 address discovery, connection policy, and SDK entry point.
- `plugins/ipv6/helper/src/`: DDNS provider protocols and request signing for Cloudflare, Alibaba Cloud DNS, DNSPod, and DuckDNS.
- `shared/plugins/src/`: Signature verification, package parser, and DDNS plugin interfaces shared by Daemon and Helper.
- `bridge/.../plugin/sdk/`: Host SDK interfaces (`Host API 1`).
- `bridge/native/`: Native build sources for Moonlight ENet, Opus, and FEC.

Official release builds exclude the plugin implementation classes above and Moonlight's native libraries; preview builds may bundle them inline. The core keeps desktop resources, encoder surfaces, input routing, TLS authentication, and hard security limits. Moonlight's core keeps host leases, hardware/input adapters, JNI bindings, Java FEC fallback, protocol DTOs, safe LAN address checks, and lightweight lifecycle scheduling, while proprietary protocol handling and Concentus remain inside the plugin.

IPv6 DDNS provider logic also lives in the IPv6 plugin and is loaded on demand by `:helper` from the same signed package, independently verified against the build-time pinned public key and current installed version. IPC payload transfer is capped at 256 KiB and reads only the committed installed IPv6 version (never caller-supplied file paths). Credential storage, configuration validation, provider-scoped HTTPS transport, and pairing security checks remain in the host — credentials are never forwarded to the daemon. When the plugin is uninstalled, public access is disabled, or an update/uninstall is in progress, DDNS update tasks do not run and active plugin instances/network callbacks are released.

## Standalone Builds

```bash
bash scripts/verify-android.sh :bridge:stageMoonlightPluginPayload :bridge:stageIpv6PluginPayload
```

Outputs:
- `bridge/build/plugins/moonlight/plugin.dex`
- `bridge/build/plugins/moonlight/libopal_enet.so`
- `bridge/build/plugins/ipv6/plugin.dex`

`.oplugin` is a custom signed code container (not an Android APK). After download, the daemon verifies its signature and loads the fixed SDK entry class via `InMemoryDexClassLoader`. Moonlight and IPv6 public access run in the daemon, while IPv6 DDNS runs in `:helper`. Signed official plugins are trusted first-party code, not an untrusted third-party sandbox.

## Package & Signature Format

The outer `OPL1` envelope contains: magic bytes, length-prefixed ASCII ID, `int64` version, `int32` Host API, length-prefixed ASCII ABI, `int64` payload length, length-prefixed SHA-256 hex digest, `uint16` signature length, DER signature, and payload. All integers are big-endian.

Signatures use `SHA256withECDSA` over LF-delimited and LF-terminated ASCII fields: `OpalDeskPlugin/1`, ID, version, API, ABI, payload length, and SHA-256. The inner payload uses `OPC2`: 4-byte magic, `int32` DEX length, `int32` native length, followed by DEX (max 2 MiB) and optional ARM64 ELF binary (max 4 MiB). IPv6 must carry zero native bytes; Moonlight must carry both DEX and native code. The host public key is pinned at build time; packages and manifests can never supply trust keys.

```bash
python3 scripts/package-official-plugin.py \
  --id moonlight --version-name 1.0.0 --abi arm64-v8a \
  --dex bridge/build/plugins/moonlight/plugin.dex \
  --native bridge/build/plugins/moonlight/libopal_enet.so \
  --key /path/to/private-release-key.pem \
  --output dist/opaldesk-moonlight.oplugin

python3 scripts/package-official-plugin.py \
  --id ipv6 --version-name 1.0.0 --abi any \
  --dex bridge/build/plugins/ipv6/plugin.dex \
  --key /path/to/private-release-key.pem \
  --output dist/opaldesk-ipv6.oplugin
```

Never commit private keys. Installation accepts only read-only file descriptors from an authenticated `:helper` process and verifies manifest alignment, ECDSA signature, SHA-256 digest, API/ABI compatibility, and fixed entry classes. Installing a plugin does not automatically start its service. Once Moonlight's native library is loaded, restart the engine before updating or uninstalling; disable public access before updating IPv6. Uninstalling IPv6 disables only public IPv6 access and leaves standard LAN listeners untouched.

## Plugin Center & Settings Registration

The Phone Console exposes a dedicated **Plugins** screen and DeX Settings exposes a **Plugin Center** category, consolidating installation, updates, removal, and configuration in one place. Helper's `OfficialPluginCatalog` registers official plugin IDs, display names, pinned release channels, download size caps, version state, and session constraints for shared use across UI, downloader, and update checks.

Plugins declare settings via SDK `settings()` returning `PluginSettings`: each `Option` carries a stable ID, kind, localized titles and descriptions. Supported kinds are `INFO`, `SECTION`, `HOST_PANEL`, `SWITCH`, `SELECT`, `SLIDER` (integer range + step), `INPUT` (non-sensitive text), and `ACTION` (reset to defaults). Host panels register renderers by `pluginId.optionId`; generic controls require no dedicated host renderer. Moonlight registers `streaming` and verbose diagnostics; IPv6 registers `public_access`, `ddns`, pending pairing cap, and invite lifetime (applied on next public access start without exceeding host TLS security ceilings). The host validates option counts, string lengths, duplicate IDs, and panel permissions — never accepting arbitrary class names or dynamic UI code. Declarations are verified before install and evicted on uninstall/update.

Generic settings are persisted atomically per plugin ID by the daemon with strict official/preview isolation. Reads and writes bind to the installed version and validate types/bounds; unknown fields are ignored and invalid values fall back to defaults. Settings persist across uninstall/reinstall and can be cleared via Reset to Defaults without erasing paired device trusts or DDNS credentials. `INPUT` must never store passwords or tokens; `ACTION` currently permits only host-executed reset.

## Versioning & Updates

Each plugin uses independent `MAJOR.MINOR.PATCH` versioning encoded as `MAJOR * 1000000 + MINOR * 1000 + PATCH` (0–999 per segment), decoupled from `Host API 1`. Distinct contents must never reuse a version number.

Packaging emits both the full `.oplugin` archive and a lightweight `.oplugin.manifest` signed header. Plugin Center checks manifests automatically or on demand to display installed vs. latest versions and re-verifies manifest-to-package equality on install. Persistent version/digest ledgers and pending install transactions enforce downgrade protection, atomic recovery, and rejection of modified payloads carrying an identical version.

## Release Workflow

Trigger GitHub Actions workflow `.github/workflows/plugins-release.yml` to build a chosen plugin and version independently. Configure Repository Variable `OPALDESK_PLUGIN_PUBLIC_KEY` (Base64 DER EC public key) and Secret `OPALDESK_PLUGIN_SIGNING_KEY` (matching PEM private key). Official release builds require `officialPluginMode=official` and a valid public key, and forbid bundling Moonlight's native library inline. Preview builds use `preview` mode.

| Plugin | Pinned Release Tag | Assets |
| --- | --- | --- |
| Moonlight | `plugins-moonlight` | `opaldesk-moonlight.oplugin` & `.manifest` |
| IPv6 | `plugins-ipv6` | `opaldesk-ipv6.oplugin` & `.manifest` |

Always upload the `.oplugin` package before its matching `.manifest`. Independent plugin tags must never become the main host APK's latest release. The workflow produces reviewable artifacts and does not auto-publish publicly.

Prior to publishing a production host APK, `scripts/verify-published-plugins.sh` fetches both public packages and manifests from their live download URLs and verifies ECDSA signatures, digests, SDK/ABI compatibility, and core class isolation against the host's pinned build public key.

## Verification

```bash
bash scripts/verify-official-plugin-build.sh
# Verify daemon, standalone DEXs, signatures, and core isolation only (skip Helper build)
bash scripts/verify-official-plugin-build.sh --bridge-only
```

This script uses ephemeral test keys to validate official builds, manifest/package parity, DEX class definitions, and exclusion of plugin classes, Concentus, and Moonlight native libraries from the official daemon JAR and host APK. Debug APKs generated with ephemeral test keys are strictly for local verification and must never be released. Full real-device validation (dynamic loading, Moonlight end-to-end streaming, IPv6 public access, update/uninstall flows, and casting regression checks) is required before public release.
