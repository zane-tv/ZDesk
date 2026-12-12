# Official Plugin Registration & Development Guide

Applies to `Host API 1`. This specification governs official first-party plugins maintained inside the **ZDesk** repository (`zane-tv/ZDesk`) and is not an arbitrary third-party plugin sandbox. The runtime currently trusts only `moonlight` and `ipv6`; introducing a new plugin ID requires coordinated updates to host code and build scripts. Adding generic settings to an existing plugin usually requires no navigation or renderer changes.

## 1. Registration Architecture

| Layer | Location | Responsibility |
| --- | --- | --- |
| Identity & Signing | `shared/plugins/src/.../plugin/OfficialPluginVerifier.java`, `OfficialPluginPackage.java`, `OfficialPluginCodePayload.java` | Pinned trusted IDs, Host API, ABI, versioning, bounds, and signature format |
| SDK Contract | `bridge/src/io/github/lengsukq/opaldesk/daemon/plugin/sdk/` | Interfaces and settings schema shared between host and plugins (excluded from plugin DEX) |
| Plugin Implementation | `plugins/<id>/src/`; IPv6 Helper code in `plugins/ipv6/helper/src/` | Fixed SDK entry points and feature logic |
| Host Runtime | `bridge/src/.../plugin/PluginCodeRuntime.java`, `OfficialPluginRuntime.java`, `OfficialPluginStore.java` | Signature-verified loading, lifecycle control, atomic install transactions, version ledger |
| Settings Policy & Store | `bridge/src/.../plugin/PluginSettingsPolicy.java`, `PluginConfigStore.java` | Host panel allowlist, version binding, value validation, atomic persistence |
| UI Catalog | `helper/src/.../plugins/OfficialPluginCatalog.kt` | Display names, release download URLs, size caps, versions, availability |
| Settings Renderer | `helper/src/.../ui/PluginSettingsRenderer.kt` | Renders generic options from declarations and dispatches allowlisted host panels |

Flow: Official catalog -> download signed manifest & package -> host verifies ID / API / ABI / version / signature / SHA-256 -> load fixed entry point & validate settings schema -> commit install -> Plugin Center loads settings -> user explicitly enables service.

Official mode loads verified DEX bytes via `InMemoryDexClassLoader`, requiring the entry class to originate from that loader and implement the declared contract. Preview mode may bundle implementations inline. Signed plugin code runs with host process privileges, not inside a third-party sandbox.

## 2. Registered Official Plugins

| ID | Daemon Entry Point (under `io.github.lengsukq.opaldesk.extensions`) | SDK Interface | ABI |
| --- | --- | --- | --- |
| `moonlight` | `moonlight.MoonlightExtensionImpl` | `MoonlightExtension` | `arm64-v8a` |
| `ipv6` | `ipv6.Ipv6ExtensionImpl` | `Ipv6Extension` | `any` (no native code) |

IPv6 additionally provides Helper entry point `io.github.lengsukq.opaldesk.extensions.ipv6.DdnsProviderImpl` implementing `shared/plugins/src/.../plugin/sdk/DdnsProviderExtension.java`, verified and loaded from the same signed package by `DdnsPluginRuntime.kt`. DDNS credentials stay strictly in the host and never enter generic plugin settings or the daemon.

Each daemon entry point returns `apiVersion() == 1` and implements `settings()`. Plugins must consume declared SDK capabilities rather than constructing host UI directly or bypassing host security checks. Any newly declared setting must actually be read and honored by runtime logic.

## 3. Registering Settings on an Existing Plugin

Return `new PluginSettings(List.of(...))` from `*ExtensionImpl.java`'s `settings()` method. Example based on IPv6's existing generic options (always reuse existing IDs when editing rather than duplicating them):

```java
import io.github.lengsukq.opaldesk.daemon.plugin.sdk.PluginSettings;
import java.util.List;

@Override
public PluginSettings settings() {
    return new PluginSettings(List.of(
        new PluginSettings.Option(
            "pending_limit", PluginSettings.Kind.SELECT,
            "Pending pairing limit", "Pending pairing limit",
            "Limit unauthenticated public connections", "Limit unauthenticated public connections",
            "4", List.of(
                new PluginSettings.Choice("1", "1", "1"),
                new PluginSettings.Choice("2", "2", "2"),
                new PluginSettings.Choice("3", "3", "3"),
                new PluginSettings.Choice("4", "4", "4")
            ), 0, 0, 0),
        new PluginSettings.Option(
            "invite_minutes", PluginSettings.Kind.SLIDER,
            "Pairing QR lifetime (minutes)", "Pairing QR lifetime (minutes)",
            "Applies next time public access starts", "Applies next time public access starts",
            "5", List.of(), 1, 5, 1)
    ));
}
```

This snippet illustrates two generic options; the real IPv6 implementation also includes dedicated host panels, sections, and a reset action — do not overwrite the full list with this snippet. `Ipv6ExtensionImpl.limits(Map<String, String>)` consumes these values while the host still enforces hard security caps.

| Kind | Purpose | Value & Behavior |
| --- | --- | --- |
| `INFO` | Informational text | No stored value |
| `SECTION` | Group heading | No stored value |
| `HOST_PANEL` | Dedicated host-rendered UI | Must be allowlisted in both Daemon policy and Helper renderer |
| `SWITCH` | Boolean toggle | String `"true"` or `"false"` |
| `SELECT` | Single-choice picker | Default and stored values must match a declared `Choice.value` |
| `SLIDER` | Integer slider | `min`, `max`, `step`; previews while dragging, commits on release |
| `INPUT` | Non-sensitive short text | `max` defines max length; commits on Apply |
| `ACTION` | Reset to defaults | Currently supports only ID `reset_settings`, submitting empty string on confirmation |

### Field Validation Rules

- At most 16 options per plugin; IDs match `[a-z][a-z0-9_]{0,47}`, unique within a plugin, and must remain stable once shipped.
- Both localized title slots are required (max 80 chars each); descriptions are optional (max 300 chars each); defaults and input values max 256 chars; ISO control characters are rejected.
- `SELECT` allows at most 8 distinct choices; each choice value and label must be non-empty and max 48 chars. Non-`SELECT` kinds must pass an empty choice list.
- `SLIDER` bounds must stay within `-100000..100000`, `min < max`, `step >= 1`, range evenly divisible by `step`, and at most 1,000 steps; stored as canonical decimal integer strings.
- `INPUT` requires `max` in `1..256`; never store passwords, tokens, or private keys in generic plugin config.

## 4. Registering Dedicated Host Panels

Use `HOST_PANEL` only when generic controls cannot represent the workflow. Registration requires updating three places together:

1. Declare `Option("panel_id", Kind.HOST_PANEL, ...)` inside the plugin's `settings()`.
2. Allowlist `panel_id` under that plugin's ID in `PluginSettingsPolicy.java` (`PANELS`). Never authorize panels belonging to another plugin.
3. Register the host Compose renderer under `pluginId.optionId` in `PluginSettingsRenderer.kt` (`panelRenderers`). Renderers receive connection state, locale flag, and values while the host retains ownership of permissions, busy states, and session lifecycle.

Current allowlist: `moonlight.streaming` (streaming, pairing, verbose diagnostics); `ipv6.public_access` (public access controls & pairing QR); `ipv6.ddns` (interactive DDNS controls shown only when public access is active on the main phone screen). Unregistered panels fail host declaration validation; missing UI renderers show an unsupported placeholder. Generic controls need only be declared in `settings()`.

## 5. Configuration & Lifecycle Rules

- Phone Console **Plugins** and DeX Settings **Plugin Center** share the exact same catalog and settings renderer. Generic setting edits require an active engine connection, interactive phone-screen eligibility where applicable, and serialized saves.
- Helper reads and writes `(pluginId, installedVersion, optionId, stringValue)` via `BridgeClientOfficialPlugins.kt` and refreshes after commit; the daemon validates types and verifies version alignment.
- Config files persist atomically per plugin ID with strict official/preview isolation. Unknown keys are ignored and invalid values revert to defaults. Uninstall/reinstall preserves generic settings; Reset to Defaults clears generic values without touching trusted devices or DDNS credentials.
- Installing never auto-enables streaming or public access; updating/uninstalling invalidates cached declarations. Moonlight requires an engine restart once its native library is loaded; IPv6 requires disabling public access prior to update (uninstalling never stops standard LAN listening).
- Clearly document whether each setting takes effect immediately, on next session, or after restart. Never perform disk I/O, network requests, or config parsing on per-frame casting or input hot paths.

## 6. Adding a New Official Plugin ID

Runtime self-registration of arbitrary IDs is intentionally unsupported. Adding a new official plugin requires full host integration:

1. Define a stable ID, SDK interface, fixed entry class, permissions, resource ownership, and teardown semantics.
2. Register the ID in trusted-ID verification, package parsing, and compatibility checks; extend loading, install/uninstall, status/settings IPC, config policies, and unit tests. Unknown IDs must fail closed.
3. Place implementation code in an isolated source directory and update `bridge/build.gradle.kts` source sets, standalone DEX/native staging, and host exclusion rules so plugin code never leaks into official host artifacts.
4. Register the plugin in `OfficialPluginCatalog` (download URLs, versions, size limits, install/update guards) and add any `HOST_PANEL` renderers per Section 4.
5. Update `scripts/package-official-plugin.py`, `verify-official-plugin-artifacts.py`, `verify-published-plugins.sh`, and `.github/workflows/plugins-release.yml` for the new ID, ABI, and assets.
6. Add full automated tests and perform real-device QA before releasing independently. Breaking SDK changes require bumping `Host API` and coordinating host upgrades.

## 7. Versioning, Signing & Release Verification

Versions follow `MAJOR.MINOR.PATCH` (0–999 per segment), encoded as `MAJOR * 1000000 + MINOR * 1000 + PATCH` (`> 0`). Every payload modification must increment the version; downgrades and same-version digest mismatches are rejected.

See [Official Plugins README](README.md) for packaging commands, production key variables, pinned release tags, and publication gates.

```bash
# Verify SDK, signatures, native staging, and core DEX isolation using ephemeral keys
bash scripts/verify-official-plugin-build.sh

# Verify live publicly published plugin archives against the pinned production public key
bash scripts/verify-published-plugins.sh
```

The second command requires `ORG_GRADLE_PROJECT_officialPluginPublicKey` and an official-mode `bridge/build/libs/opaldesk.jar`. Ephemeral keys must never be used for production releases.

Verification focus: valid signature, tampered signature/digest/ID/API/ABI, downgrade rejection, duplicate IDs, invalid defaults, unauthorized panels, uninstalled state, config read/write/reset, interrupted installs, update/uninstall restart guards, and zero casting performance regression.
