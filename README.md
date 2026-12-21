# 🎯 SanketKheni Muse Patches

Patches for **Muse from Meta** (`com.facebook.aura`) for use with [Morphe](https://morphe.software).
Meta currently offers Muse as a US beta and hides the glasses-connect flow from accounts outside the US.
These patches make the app offer the glasses connect flow and report the country as the US.

> Not affiliated with Meta or the Morphe project.

### How to use these patches

Click the button below, or manually add this repo URL to Morphe Manager:
https://github.com/nayan601/muse-morphe-patches

<a href="https://morphe.software/add-source?github=nayan601/muse-morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## 🩹 Patches

- **Force glasses connect as offered** — makes the glasses feature state report `NOT_SET_UP`
  instead of hidden or unavailable, so the setup flow opens outside the US beta.
- **Force country as US** — replaces the SIM/network country resolver with `"us"` so region-gated
  features do not see an unsupported country.

Both patches are enabled by default and match the app structurally, so they are not tied to a
particular app version. Validated against `com.facebook.aura` 21.0.0.12.138 (version code 1062601645).

Diagnostic logging is included while testing: when the patched methods run they log lines tagged
`MuseMorphe` (`ForceUsCountry: returning us` and `ForceGlasses: returning NOT_SET_UP`). See
[SETUP_AND_TESTING.md](SETUP_AND_TESTING.md) for the tester setup, log collection scripts
(`collect-muse-logs.sh` / `collect-muse-logs.bat`) and what to report back.

For agents/tester setup, see [AGENT_SETUP.md](AGENT_SETUP.md) or download the ready test kit zip from
the [test-kit-v1.0.0 release](https://github.com/nayan601/muse-morphe-patches/releases/tag/test-kit-v1.0.0).

<!-- PATCHES_START -->
> **[v1.0.0](https://github.com/nayan601/muse-morphe-patches/releases/tag/v1.0.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**2 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Muse**](PATCHES.md#muse-comfacebookaura) | 2 | — | [`com.facebook.aura`](https://play.google.com/store/apps/details?id=com.facebook.aura) |
<!-- PATCHES_END -->

## 🛠️ Building locally

- Run `./gradlew :patches:buildAndroid`
- The built patch bundle is in `patches/build/libs/patches-*.mpp`
- Load the `.mpp` file in [Morphe Desktop](https://github.com/MorpheApp/morphe-desktop) to patch the
  Muse APK.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

SanketKheni Muse Patches are licensed under the [GNU General Public License v3.0](LICENSE).
