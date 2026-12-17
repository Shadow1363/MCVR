# Lossless Scaling investigation

Test 24 targets native headset frames. It does not read, load or distribute a DLL. Keep the native measurement separate from any future frame interpolation test.

The [Windows application](https://store.steampowered.com/app/993090/Lossless_Scaling/) targets Windows. The [Vulkan port configuration](https://lsfg-vk.dev/docs/configuration/configuration-options/) currently specifies lsfg-vk.dll. The [v2 release notes](https://lsfg-vk.dev/blog/release-v2.0.0/) describe correcting older Lossless.dll paths. Copying a Windows file into MCVR would still leave the PS5 without a compatible processing pipeline.

The [current upstream license change](https://lsfg-vk.dev/blog/important-changes-to-lsfg-vk/) matters for public builds. The [CC BY-NC-ND terms](https://creativecommons.org/licenses/by-nc-nd/4.0/) restrict distribution of adaptations. Before shipping a modified port, obtain integration permission or identify an independently licensed implementation and verify applicable terms for user-supplied assets. Keep proprietary files out of source, logs and release assets.

## Future feasibility test

- Verify PS5 Vulkan features, shader compatibility and memory requirements before adding an option.
- Measure separate left and right eye histories with synchronized stereo output and predicted headset poses. MCVR sends stereo buffers to Ghost-VR separately from TV presentation. Interpolating the TV mirror alone would leave headset delivery unchanged.
- Compare 60 real frames plus 60 generated frames against built-in 60-to-120 reprojection and native 90 and 120 modes. Report real and generated frames separately. Measure latency, hand and HUD artifacts, stereo consistency and recovery after tracking loss before considering release.
