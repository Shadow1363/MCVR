# MCVR standalone apps · Test 84

Select an installed instance in MCVR. Enable any online guest seats first. Press Triangle and choose **Save standalone app**. If prompted, confirm the shared library copy, restart MCVR, wait for verification and save again. The original library remains a backup. Allow space for the whole library plus roughly 250 MB per app. Shared storage includes account data. Only use it on a trusted console.

For older shortcuts choose **Recreate standalone app with a new title ID**. Close MCVR and open the new title from PS Home. Each standalone title runs its own MCVR executable and Java runtime and checks the selected instance and saved accounts in the shared library. It needs no launcher service. The ZIP export contains the runtime, artwork, instance ID and metadata. Account files and worlds remain in the library.

Use **Triangle → Delete shortcut** in the main app and confirm the title ID. This removes matching homebrew files. The PS5 may keep a cached icon until refreshed. Unknown files prevent removal. Disable direct launch separately to revoke all saved launches for this instance. Recreate apps for runtime updates.

The C forwarder in this directory is retained for historical tests. Test 84 builds the standalone runtime from the main app in build-display/package.py.
