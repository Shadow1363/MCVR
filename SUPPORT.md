# Reports and diagnostics

From the instance screen, open **Browser uploads / Reports**. Scan the QR code on a phone on the same trusted network, then tap **Report a bug or share a working mod**. The reports link is available before upload pairing. Keep MCVR open. During gameplay you can also visit `http://<PS5-IP>:8765/support` directly.

### Report a bug

Describe the steps, expected result and what happened. Include your firmware, game version and relevant mods. **Preview recent VR log** reads only the current build's matching numeric diagnostic lines from the local PS5, up to 40 lines. They may span multiple launches. Review or edit the excerpt, then choose **Save report** to download the text file. You can report without logs.

### Share a working mod

Enter the mod name, exact version, original HTTPS project link, dependencies and what you tried in VR. Mention menu behavior, both eyes and controller input. The form accepts a recommendation, not a mod binary. Switching to the mod form clears the log preview.

### Choose how to share

- **Save report** works without GitHub access. Send the saved file to the maintainer through your agreed private channel.
- **Review on GitHub** opens an issue draft containing your entered text in the URL. This can appear in browser history. The log excerpt stays out of that URL. Attach the reviewed text file yourself if needed and submit the issue on GitHub. Private repository access is required.
- With repository access, you can also [report a bug](https://github.com/Shadow1363/ProsperoCraft-PSVR2/issues/new?template=bug.md) or [recommend a mod](https://github.com/Shadow1363/ProsperoCraft-PSVR2/issues/new?template=mod.md) directly.

The existing diagnostics server is read-only and accessible on the local network without a pairing code. Use a trusted network. Never forward port 8765 to the internet. Leave pairing codes, tokens, account details, world files, server addresses and full startup logs out of reports. Report a possible security issue privately to the maintainer.
