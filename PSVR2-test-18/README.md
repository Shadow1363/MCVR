# MCVR v0.3.1 • Test 18

Back up your worlds and install the complete PPSA73642 folder over v0.3. Verify the existing MCVR library is available before testing a new instance.

## Console pass

- [ ] Confirm the MCVR tile and earlier installation coexist. Open Settings. Both Color theme and its selector should say MCVR. Switch to Ocean and back, then relaunch.
- [ ] Select **Fabric PSVR2**. Check that 26.3 and the MCVR icon appear. Name it Sky, install it and check Installed Mods for unexpected Controlify files.
- [ ] Rename Sky and duplicate it. Check both profiles and icons on console and in the browser. Choose a different icon and relaunch to verify persistence.
- [ ] In a fresh library, create an ordinary Fabric instance called psvr2. Confirm it keeps regular Fabric defaults. Separately, update a Test 16 library containing a Fabric 26.3 instance called psvr2 and verify that it becomes Fabric PSVR2.
- [ ] Select the VR profile. Verify the earlier library is unchanged. Launch with PS VR2 and Sense, test the pointer, open a world and toggle VR off and on.
- [ ] In the instance menu, open Browser uploads / Reports. Scan the QR code, then select the report link. Confirm the page opens without pairing for uploads.
- [ ] After running VR, open the report page from the same LAN. Preview the log and save a bug report. Confirm the file contains only the reviewed text. Open a GitHub draft without submitting it and check that no log appears in the URL.
- [ ] Switch to the working mod form. Confirm no bug description or log carries over. Enter a version and HTTPS project link, then save the text. Check that uploads still require pairing.
- [ ] Reopen the earlier installation and verify its worlds are still accessible.

## Host checks

The [validation record](validation.json) tracks package identity, inputs and hashes. The [checksum](SHA256SUMS) identifies this exact archive. The upstream control executable reproduced exactly, though intermediate symbols differed. Console launch, physical feedback and store installation remain unverified.
