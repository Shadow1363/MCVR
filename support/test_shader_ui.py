"""Verify the order of the compiled render hooks. This does not render an image."""
import subprocess,sys
from pathlib import Path
def dump(jar,cls,verbose=False):
    return subprocess.check_output(['javap','-classpath',jar,'-p','-c']+(['-v'] if verbose else [])+[cls],text=True)
vr=sys.argv[1]
if len(sys.argv)>2:
    shader=sys.argv[2]
    hook=dump(shader,'dev.vitrail.fabric.mixin.AfterLevelMixin',True)
    assert 'LevelRenderer;render(' in hook and 'At$Shift;.AFTER' in hook
    assert 'EngineStages.afterLevel:' in hook
    assert 'PackChain.draw:' in dump(shader,'dev.vitrail.platform.EngineStages')
    print('Vitrail runs its shader chain after LevelRenderer.render returns')
game=dump(vr,'org.vivecraft.mixin.client_vr.renderer.GameRendererVRMixin')
hook=game.split('private void vivecraft$renderFaceOverlay(',1)[1].split('private boolean',1)[0]
assert hook.index('Operation.call:') < hook.index('VREffectsHelper.renderFaceOverlay:')
effects=dump(vr,'org.vivecraft.client_vr.render.helpers.VREffectsHelper')
overlay=effects.split('public static void renderFaceOverlay(',1)[1].split('public static',1)[0]
assert 'VRRenderState.vitrailGui' in overlay, 'post-shader overlay only handles the inside-block case'
assert 'renderGuiAndShadow:' in overlay and 'restoreProjectionMatrix:' in overlay
assert 'VRRenderState.vitrailGui' in effects.split('public static void renderVROIT(',1)[1].split('public static',1)[0]
state=dump(vr,'org.vivecraft.client_vr.render.renderstates.VRRenderState')
assert 'VitrailGui.' in state
level=dump(vr,'org.vivecraft.mixin.client_vr.renderer.LevelRendererVRMixin')
assert 'VRRenderState.vitrailGui' in level.split('private void vivecraft$renderVrStuffFinal(',1)[1].split('private ',1)[0]
print('PASS late eye HUD hook and early-pass guards')

import os,tempfile
with tempfile.TemporaryDirectory() as tmp:
    check=Path(tmp)/'Check.java'
    check.write_text("""
import org.vivecraft.client_vr.provider.psvr2.VitrailGui;
public class Check {
    public static void main(String[] args) throws Exception {
        assert !VitrailGui.active();
        if (args.length == 0) return;
        var flag = Class.forName("dev.vitrail.render.PackChain").getField("enabled");
        for (boolean b : new boolean[]{true,false,true}) {
            flag.setBoolean(null,b);
            assert VitrailGui.active() == b;
        }
    }
}
""")
    chain=Path(tmp)/'PackChain.java'
    chain.write_text("""
package dev.vitrail.render;
public class PackChain {
    public static boolean enabled;
    public static boolean drawingPack() { return enabled; }
}
""")
    for source,args in [(check,[]),(chain,['toggle'])]:
        subprocess.run(['javac','-d',tmp,'-cp',vr,source],check=True)
        subprocess.run(['java','-ea','-cp',tmp+os.pathsep+vr,'Check',*args],check=True)
print('PASS absent Vitrail and live pack toggles')
