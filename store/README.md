# ProsperoStore preparation

**Private preparation only.** The [listing](apps/PPSA73642.json) points to a future v0.3 release. No listing, reservation, release or catalog pull request has been published. Test the [separate install](../PSVR2-test-16/README.md) on PS5 before approving a release.

| Field | Candidate |
| --- | --- |
| Name | MCVR |
| Title ID | PPSA73642 |
| contentVersion | 00.003.016 |
| Proposed tag | v0.3 |
| Release asset | PPSA73642.zip |
| Catalog section | Games / PC ports |

ProsperoCraft already uses PPSA99874. The new ID was absent from the catalog at revision [2fc429a](https://github.com/darkxex/ps5-homebrew-catalog/tree/2fc429a5a00694d9a687ea1cec4d84c5fb898911). A local check does not reserve it. MCVR adds stereoscopic headset output, Sense motion controls and a native Vivecraft provider.

## Local checks

From the project root, after packaging, run the following. The last command expects a checkout of the [catalog](https://github.com/darkxex/ps5-homebrew-catalog) under build-display/catalog.

```sh
python3 store/prepare.py
(cd PSVR2-test-16 && shasum -a 256 -c SHA256SUMS)
(cd build-display/catalog && python3 -m catalog check --apps-dir ../../store/apps)
```

The generator checks the exact archive against its checksum, folder, icon and metadata. The official offline checker validates the listing format. Neither verifies a live public asset or hardware behavior.

## After a release is approved

- Review the distribution rights, corresponding source, license files and upstream notices. Keep private work and tester logs out of public artifacts.
- Confirm the title ID remains available. Recheck the repository name in support/index.html and store/prepare.py before a rebuild if the distribution repository changes.
- Follow the [submission guide](https://github.com/darkxex/ps5-homebrew-catalog/blob/main/docs/submitting.md). A public repository and published GitHub release are needed. Keep sce_sys/param.json and sce_sys/icon0.png identical to the tested ZIP at the release tag.
- Use the exact tested ZIP. Verify the public download digest and icon, then submit only apps/PPSA73642.json for catalog review. Increase contentVersion for subsequent builds and never replace an already listed asset.
