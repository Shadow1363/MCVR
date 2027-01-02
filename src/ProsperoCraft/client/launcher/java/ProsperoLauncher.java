import java.nio.file.*;
import java.util.*;

/** Controller model. Native UI is independent; downloads and authentication use workers. */
public final class ProsperoLauncher {
 static final int FIELD_COUNT=135;
 private static final int SETTINGS_CONTROLS=5,SETTINGS_ROWS=12,SETTINGS_VISIBLE=6;
 private static final int KEYBOARD_PICKER=44,MEMORY_PICKER=13,MOD_VERSION_PICKER=17;
 private String versionProject,versionTitle;
 private List<ProsperoModrinth.Release> releases=List.of();
 private List<String> releaseLabels=List.of();
 private static final int GUEST_PICKER=15,GUEST_REMOVE=16;
 private List<ProsperoGuestAccounts.Action> guestChoices=List.of();
 private ProsperoGuestAccounts.Action pendingGuest;
 private String guestLogin="";
 private record Seat(UUID profile,ProsperoAuth.Session account){}
 private final Map<Integer,Seat> onlineSeats=new HashMap<>();
 private ProsperoAuth.Session onlineHost;
 private String onlineInstance;

 private void disarmGuest(){
  onlineSeats.clear();onlineHost=null;onlineInstance=null;
 }

 private void pruneSeats(){
  long now=System.currentTimeMillis();
  if(session==null||session!=onlineHost||localProfileSelected()||!session.valid(now)
      ||detail==null||!detail.couch||!detail.id.equals(onlineInstance)){disarmGuest();return;}
  onlineSeats.values().removeIf(s->!s.account.valid(now)||s.account.id.equalsIgnoreCase(session.id));
 }

 void enableSeat(int slot,UUID profile,ProsperoAuth.Session verified)throws ProsperoGuestAccounts.Problem{
  pruneSeats();
  long now=System.currentTimeMillis();
  if(slot<1||slot>3||detail==null||!detail.couch||session==null||localProfileSelected()
      ||!session.valid(now)||!verified.valid(now)||session.id.equalsIgnoreCase(verified.id))
   throw new ProsperoGuestAccounts.Problem("Check guest and host sign-ins.");
  if(onlineSeats.containsKey(slot)||onlineSeats.values().stream().anyMatch(s->s.profile.equals(profile)||s.account.id.equalsIgnoreCase(verified.id)))
   throw new ProsperoGuestAccounts.Problem("Disable the existing seat first.");
  onlineHost=session;onlineInstance=detail.id;
  onlineSeats.put(slot,new Seat(profile,verified));
 }

 void publishSeats(){
  pruneSeats();
  for(int seat=1;seat<=3;seat++){
   String key="mcvr.online.guest."+seat;
   Seat enabled=onlineSeats.get(seat);
   if(enabled==null)System.clearProperty(key);else System.setProperty(key,enabled.account.name);
  }
 }

 // Only the verified display name is published. Credentials stay in memory.
 public static synchronized Object takeCouchUser(int slot)throws Exception{
  Class<?> caller=StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass();
  if(!caller.getName().equals("dev.couchcraft.net.OnlineGuest")||current==null)return null;
  current.pruneSeats();
  var seat=current.onlineSeats.get(slot);
  if(seat==null)return null;
  var guest=seat.account;
  String id=guest.id;
  UUID uuid=UUID.fromString(id.substring(0,8)+"-"+id.substring(8,12)+"-"+id.substring(12,16)+"-"+id.substring(16,20)+"-"+id.substring(20));
  Class<?> type=Class.forName("net.minecraft.client.User",true,caller.getClassLoader());
  return type.getConstructor(String.class,UUID.class,String.class,Optional.class,Optional.class)
   .newInstance(guest.name,uuid,guest.accessToken(),Optional.empty(),Optional.empty());
 }

 public static synchronized void finishCouchUser(){
  Class<?> caller=StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass();
  if(caller.getName().equals("dev.couchcraft.net.OnlineGuest")&&current!=null)current.disarmGuest();
 }

 private static final int HOME_TILE=22,TILE_LIST=23,TILE_DELETE=24,TILE_COPY=25;
 private List<String> tileIds=List.of();
 private String deleteTitle="";
 private ProsperoTile.Plan tilePlan;
 private volatile String tileStage="";
 private String tileError="",tileNotice="";
 private boolean tilePending,tileConfirm;
 private String tileHost(){
  return localProfileSelected()?"local/"+library.settings().localPlayer:
   session!=null&&session.valid(System.currentTimeMillis())?"java/"+session.id:"";
 }
 private void tileFailed(String stage){
  tilePending=false;tileConfirm=false;tilePlan=null;launch=launchPrepared=awaitingTutorial=false;
  disarmGuest();tileError=stage;
  message="Home launch stopped. Check "+stage+" in MCVR.";feedback("error");
  System.err.println("MCVR_HOME result=FAILED stage="+stage);
  cached=null;
 }
 private void startTile(String id){
  tab=0;row=0;top=false;page=0;tileError=tileNotice="";
  try{
   tilePlan=ProsperoTile.load(library.root,id);
   detail=library.instances().stream().filter(i->i.id.equals(id)).findFirst().orElseThrow();
   page=4;selected=library.instances().indexOf(detail);
   if(!detail.ready||!launchable(detail.version,detail.loader)){tileFailed("instance installation");return;}
   tilePending=true;tileStage="host sign-in";cached=null;
  }catch(Exception bad){tileFailed("saved instance");}
 }
 private void verifyTile(){
  var plan=tilePlan;var instance=detail;
  if(tileHost().isEmpty()||!tileHost().equals(plan.host())){tileFailed("host sign-in");return;}
  tilePending=false;disarmGuest();awaitingTutorial=false;cached=null;
  runTask("HOME",attempt->{
   try{
    if(!plan.guests().isEmpty()){
     tileStage="guest profiles";
     var manager=new ProsperoGuestAccounts(library,instance);
     for(var pair:new TreeMap<>(plan.guests()).entrySet()){
      tileStage="P"+(pair.getKey()+1)+" sign-in";
      var profile=pair.getValue();
      if(!manager.linked(profile))throw new java.io.IOException();
      var verified=manager.authenticate(profile,auth,accountView(attempt),()->cancelled(attempt));
      synchronized(this){
       if(cancelled(attempt))return;
       manager.save(profile,session.id,verified,auth.refreshCredential(verified));
       enableSeat(pair.getKey(),profile,verified);
      }
     }
    }
    tileStage="game files";
    var installed=installer.ensure(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),false);
    ensureFabricCache(instance,attempt,false);
    installDefaultContent(instance,attempt);repairDependencies(instance,attempt,false);
    synchronized(this){
     if(cancelled(attempt))return;
     prepareLaunch(instance,installed);
     if(!launch)throw new java.io.IOException();
     System.err.println("MCVR_HOME result=READY guests="+onlineSeats.size());
     tilePlan=null;cached=null;
    }
   }catch(Exception failure){
    synchronized(this){if(!cancelled(attempt))tileFailed(tileStage);}
   }
  });
 }
 private void homeChoice(int action)throws Exception{
  if(action==0)return;
  tileError=tileNotice="";
  if(action==2){startTile(detail.id);return;}
  if(action==3){openWeb();return;}
  if(action==4){
   Files.deleteIfExists(ProsperoTile.file(library.root,detail.id));
   tileNotice="Direct launch disabled. Remove the tile separately on PS5.";return;
  }
  if(action==6){
   try{tileIds=ProsperoTile.tiles(ProsperoTile.HOME,detail.id);}
   catch(java.io.IOException bad){tileNotice="Cannot read the homebrew folder.";return;}
   if(tileIds.isEmpty()){tileNotice="No matching shortcut folders found.";return;}
   dropdown(TILE_LIST,0);return;
  }
  if(library.root.equals(ProsperoTile.LEGACY)){dropdown(TILE_COPY,0);return;}
  pruneSeats();
  if(!detail.ready){tileNotice="Play this instance once before saving a shortcut.";return;}
  if(tileHost().isEmpty()){tileNotice="Choose a profile or sign in under Accounts first.";return;}
  var guests=new TreeMap<Integer,UUID>();
  onlineSeats.forEach((seat,entry)->guests.put(seat,entry.profile));
  boolean fresh=action==5;
  var plan=ProsperoTile.save(library,detail,tileHost(),guests,fresh);
  if(!library.root.equals(ProsperoTile.SHARED)){
   tileNotice="Saved settings. Shared storage required for standalone play.";return;
  }
  if(!Files.isRegularFile(ProsperoTile.APP.resolve("assets/mcvr-home/runtime.json"))){
   tileNotice="Create standalone apps from the main MCVR installation.";return;
  }
  var instance=detail;
  message="Creating standalone app and verifying files…";
  runTask("STANDALONE",attempt->{
   String result;
   try{
    var files=ProsperoTile.files(ProsperoTile.APP,instance,plan);
    boolean created=ProsperoTile.install(ProsperoTile.APP,ProsperoTile.HOME,plan,files);
    result=created?"Verified "+plan.title()+". Close MCVR, then open the new app.":plan.title()+" already exists. Recreate for a new ID.";
   }catch(java.io.IOException|UnsupportedOperationException denied){
    result="Install failed for "+plan.title()+". Check free space or use Browser / export.";
    System.err.println("MCVR_HOME install failed "+denied.getClass().getSimpleName());
   }
   synchronized(this){if(!cancelled(attempt)){message="";tileNotice=result;cached=null;}}
  });
 }

 private void guestAccounts()throws Exception{
  var manager=new ProsperoGuestAccounts(library,detail);
  pruneSeats();
  Map<Integer,UUID> enabled=new HashMap<>();
  onlineSeats.forEach((slot,seat)->enabled.put(slot,seat.profile));
  guestChoices=manager.actions(enabled);
  if(guestChoices.isEmpty()){
   message="Join a local world with a guest first, then return to Guest accounts.";
   return;
  }
  dropdown(GUEST_PICKER,0);
 }

 private void finishGuestLogin(){
  guestLogin="";code="";uri="";page=4;row=3;top=false;cached=null;
 }

 private void guestChoice()throws Exception{
  int index=row;
  page=4;row=3;top=false;listFirst=listReturnFirst;
  if(dropdownKind==GUEST_REMOVE){
   var target=pendingGuest;
   pendingGuest=null;
   if(index==1&&target!=null){
    new ProsperoGuestAccounts(library,detail).unlink(target.guest().id());
    onlineSeats.values().removeIf(s->s.profile.equals(target.guest().id()));
    message="Guest unlinked on this console. Local saves are unchanged.";
   }
   return;
  }
  var action=guestChoices.get(index);
  guestChoices=List.of();
  if(action.remove()){
   pendingGuest=action;
   dropdown(GUEST_REMOVE,0);
   return;
  }
  var guest=action.guest();
  var instance=detail;
  var manager=new ProsperoGuestAccounts(library,instance);
  manager.checkCapacity(guest.id());
  if(action.seat()>0){
   pruneSeats();
   if(onlineSeats.containsKey(action.seat())){
    onlineSeats.remove(action.seat());
    message="P"+(action.seat()+1)+" online disabled. Account remains linked.";return;
   }
   if(session==null||localProfileSelected()||!session.valid(System.currentTimeMillis())){
    message="Sign in with the host Microsoft account first.";return;
   }
   if(!manager.linked(guest.id())){message="Link this guest first.";return;}
  }
  guestLogin=guest.name();
  page=3;row=0;
  message=manager.linked(guest.id())?"Checking saved Microsoft account...":"Connecting to Microsoft...";
  runTask("GUEST",attempt->{
   try{
    var verified=manager.authenticate(guest.id(),auth,accountView(attempt),()->cancelled(attempt));
    synchronized(this){
     if(cancelled(attempt))return;
     manager.save(guest.id(),session==null?"":session.id,verified,auth.refreshCredential(verified));
     message=guest.name()+" linked to "+verified.name+". Local worlds and inventory are unchanged.";
     if(action.seat()>0){
      enableSeat(action.seat(),guest.id(),verified);
      message="P"+(action.seat()+1)+" online enabled for "+verified.name+". "+onlineSeats.size()+" guest(s) ready. Press Options in game.";
     }
     feedback("success");
    }
   }finally{
    synchronized(this){if(!cancelled(attempt))finishGuestLogin();}
   }
  });
 }
 private ProsperoHeap heap;
 private String losslessStatus="";
 private void refreshLossless(){
  String problem=checkLossless(Path.of("/app0"));
  losslessStatus=problem.isEmpty()?"Found":problem.startsWith("Missing")?"Not found":"Check folder";
 }
 private static final long MAX_DLL_BYTES=512L*1024*1024;
 static Path findLossless(Path app)throws java.io.IOException{
  Path folder=app.resolve("lossless");
  if(!Files.isDirectory(folder,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Missing app folder lossless/.");
  try(var files=Files.list(folder)){
   var matches=files.filter(p->p.getFileName().toString().equalsIgnoreCase("Lossless.dll"))
       .filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)).limit(2).toList();
   if(matches.size()>1)throw new java.io.IOException("Keep only one Lossless.dll.");
   if(matches.isEmpty()||Files.size(matches.getFirst())==0)throw new java.io.IOException("Missing or empty lossless/lossless.dll.");
   if(Files.size(matches.getFirst())>MAX_DLL_BYTES)throw new java.io.IOException("DLL too large for this test.");
   return matches.getFirst();
  }
 }
 String checkLossless(Path app){
  try{findLossless(app);return "";}
  catch(java.io.IOException e){return e.getMessage();}
  catch(java.io.UncheckedIOException e){return "Cannot list lossless folder.";}
 }
 static java.nio.ByteBuffer readLossless(Path file,java.lang.foreign.Arena arena)throws java.io.IOException{
  try(var input=Files.newByteChannel(file,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)){
   long size=input.size();
   if(size<=0||size>MAX_DLL_BYTES)throw new java.io.IOException("Invalid DLL size");
   var bytes=arena.allocate(size,8).asByteBuffer();
   while(bytes.hasRemaining())if(input.read(bytes)<=0)throw new java.io.EOFException();
   if(input.size()!=size)throw new java.io.IOException("DLL changed during read");
   return bytes.flip();
  }
 }
 static String losslessResult(int code){
  return switch(code){
   case 0->"Passed 4 stereo pairs at 640 x 360 per eye.";
   case -1->"Missing lossless/lossless.dll.";
   case -2->"DLL unreadable.";
   case -3->"Invalid DLL format.";
   case -4->"Missing required LSFG shaders.";
   case -5->"Shader translation failed.";
   case -6->"Vulkan device or feature unavailable.";
   case -7->"Pipeline creation failed.";
   case -8->"Staging memory unavailable.";
   case -9->"Stereo dispatch failed.";
   case -10->"Incorrect midpoint. See psvr2.log.";
   default->"Test unavailable.";
  };
 }
 private int settingsFirst;
 private boolean physicalEditing=false,desktopDispatch=false;
 private ProsperoWeb web;private boolean webMutating;private int webAddress;private long webStateAt;private String webError="Stopped";
 private int feedbackSerial;private String feedbackCue="";
 private void feedback(String cue){feedbackCue=cue;feedbackSerial=feedbackSerial==Integer.MAX_VALUE?1:feedbackSerial+1;cached=null;}
 static final String[] THEMES=ProsperoTheme.NAMES;
 static final String[] BACKGROUNDS={"Gradient","Aurora","Grid","Stars","Waves","Bokeh","Phosphor","Paper","Dots","Vista","Night sky","Sunset","Polar lights"};
 interface Menu {boolean show();}
 interface Microphone {void prepare()throws java.io.IOException;}
 private final Microphone microphone;
 private static ProsperoLauncher current;
 private final ProsperoAuth auth;private final ProsperoLibrary library;private ProsperoInstall installer;
 private ProsperoNeoForge neo;
 private ProsperoFabric fabric;private final ProsperoModrinth modrinth=new ProsperoModrinth();
 private ProsperoModrinth.Local pendingUninstall;private int uninstallReturnRow;private int bindingIndex=8;private int shadowScale=100;private boolean contentInstalled,approvedView,confirmPreset;private String activeContentIcon="";private List<ProsperoModrinth.Local> localContent=List.of();private final Map<String,String> contentIcons=new HashMap<>();
 private static final int FABRIC_MCVR=2,SHARING=21;
 private int previousIcon=1;
 private static final int HORIZON=4;
 static boolean horizonSelected(){return current.detail!=null&&current.detail.horizon();}
 private String draftLoaderLabel(){return draftLoader==HORIZON?"Horizon (Rust)":draftLoader==3?"NeoForge":draftLoader==FABRIC_MCVR?"Fabric MCVR":draftLoader==1?"Fabric":"Vanilla";}
 private void selectLoader(int choice)throws java.io.IOException {
  if(choice==HORIZON){
   int index=0;
   while(index<versions.size()&&!ProsperoLibrary.HORIZON_VERSION.equals(versions.get(index).id()))index++;
   if(index==versions.size())throw new java.io.IOException("Refresh the catalog to load Horizon 26.4.1");
   versionChoice=index;
  }
  if(choice==3&&(versions.isEmpty()||!ProsperoNeoForge.supports(versions.get(versionChoice).id())))throw new java.io.IOException("Choose Minecraft 26.3 or 1.21.1 for NeoForge");
  if(choice!=0&&draftJava17()&&!(choice==1&&ProsperoFabric.java17Supported(versions.get(versionChoice).id())))throw new java.io.IOException("This loader is unavailable for the selected version");
  if(choice==FABRIC_MCVR){
   int index=0;
   while(index<versions.size()&&!ProsperoLibrary.VR_VERSION.equals(versions.get(index).id()))index++;
   if(index==versions.size())throw new java.io.IOException("Load Minecraft "+ProsperoLibrary.VR_VERSION+" first");
   versionChoice=index;
   if(draftLoader!=FABRIC_MCVR){previousIcon=draftIcon;draftIcon=ProsperoLibrary.MCVR_ICON;}
  }else if(draftLoader==FABRIC_MCVR&&draftIcon==ProsperoLibrary.MCVR_ICON)draftIcon=previousIcon;
  draftLoader=choice;
 }
 private int draftLoader=0,contentOffset=0,contentTotal=0;private String contentQuery="";private ProsperoModrinth.Kind contentKind=ProsperoModrinth.Kind.MOD;private List<ProsperoModrinth.Hit> contentHits=List.of();private List<ProsperoModrinth.Selection> contentQueue=List.of();
 private int dropdownKind,dropdownChoice,dropdownReturn,dropdownRow;
 private int selected=0,page=0,tab=0,row=0,generation=0,versionChoice=0,draftIcon=1,key=0,keyboardReturn=1;
 private boolean launchPrepared=false,awaitingTutorial=false;
 private boolean top=false,busy=false,launch=false,lowercase=false,customName=false;private String task="",message="",code="",uri="",draftName="",keyboard="",originalText="";
 private List<ProsperoInstall.Version> versions=List.of();private ProsperoLibrary.Instance detail;
 private static final boolean SENSE_GUIDE=Files.isRegularFile(Path.of("/app0/assets/java25/ports/vivecraft-psvr2.jar"));
 private static final int GUIDE_COUNT=SENSE_GUIDE?6:5;
 private int guideReturn=0,guideTab=0,guideSection=0;private boolean guideTop=false;private ProsperoOfflineAccount offlineAccount;private boolean offlineLaunch;private String localLaunchName="";
 private String fabricLoaderVersion="";private String avatar="";private final ProsperoAccountStore accounts;
 private ProsperoAuth.Session session;private Thread worker;private long completed,total,lastProgress;private String[] cached;
 private Path cacheRoot;
 private final ProsperoInstall.Source installSource;
 private Thread migrationWorker;
 private long migrationEpoch, migrationAfter;
 private boolean migrationClosed, migrationFinished;
 private final Set<String> migrationFailed=new HashSet<>();
 private String migratingId="", migrationStatus="";
 private ProsperoInstall.Receipt receipt;private java.net.URLClassLoader loader;
 ProsperoLauncher(ProsperoAuth auth)throws Exception{this(auth,ProsperoStorageRoot.current());}
 private ProsperoLauncher(ProsperoAuth auth,ProsperoStorageRoot.Selection storage)throws Exception{this(auth,storage.root(),null,()->ProsperoMicrophone.enable(true),storage.legacy());message=storage.notice();}
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source)throws Exception{this(auth,root,source,()->ProsperoMicrophone.enable(true));}
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source,Microphone microphone)throws Exception{
  this(auth,root,source,microphone,null);
 }
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source,Microphone microphone,Path legacy)throws Exception{
  this.microphone=Objects.requireNonNull(microphone);this.auth=auth;installSource=source;
  library=new ProsperoLibrary(root,legacy);accounts=new ProsperoAccountStore(root);
  offlineAccount=ProsperoOfflineAccount.load(root,System.currentTimeMillis());
  cacheRoot=root.resolve("cache");
  if(legacy!=null){
   Path original=legacy.resolve("cache");
   ProsperoStorageRoot.noLinks(original);
   if(ProsperoStorageRoot.directory(original)&&!ProsperoMigration.published(original,cacheRoot))cacheRoot=original;
  }
  fabric=new ProsperoFabric(cacheRoot);
  installer=source==null?new ProsperoInstall(cacheRoot):new ProsperoInstall(cacheRoot,source);if(library.settings().showIntro&&!Boolean.getBoolean("ps5.launcher.resume")){page=7;row=1;}if(ProsperoChannel.tempGameTest()&&!localProfileSelected()&&accounts.exists())restoreAccount();}
 static String[] run(Menu menu,ProsperoStorageRoot.Progress progress)throws Exception {
  String standalone=ProsperoTile.standalone(ProsperoTile.APP);
  var storage=ProsperoStorageRoot.current(progress);
  if(ProsperoTile.CREATION_ENABLED&&standalone==null&&storage.root().equals(ProsperoTile.LEGACY)&&ProsperoStorageRoot.marker(ProsperoTile.COPY,"share-v1")){
   Files.delete(ProsperoTile.COPY);
   ProsperoStorageRoot.noLinks(ProsperoTile.SHARED.getParent());
   Files.createDirectories(ProsperoTile.SHARED.getParent());
   storage=ProsperoStorageRoot.select(ProsperoTile.LEGACY,ProsperoTile.SHARED,ProsperoStorageRoot::probe,null,progress);
  }
  progress.update("Loading instances and settings",0,0);
  boolean cleanupFailed=false;
  try{ProsperoHorizon.cleanup(ProsperoHorizon.HOME,ProsperoHorizon.marker());}
  catch(Exception unavailable){cleanupFailed=true;}
  var auth=new ProsperoAuth();
  current=new ProsperoLauncher(auth,storage);
  current.migrationClosed=true;
  if(Boolean.getBoolean("ps5.launcher.resume"))current.resumeHorizon();
  if(cleanupFailed)current.message="Could not remove the temporary Horizon session. Check storage and restart MCVR.";
  current.heap=new ProsperoHeap(Path.of(System.getProperty("ps5.report.root","/download0")),
      System.getProperty("mcvr.heap","8"),Runtime.getRuntime().maxMemory());
  var reportRoot=System.getProperty("ps5.report.root");
  if(reportRoot!=null)current.lastFailure=ProsperoFailure.read(Path.of(reportRoot));
  String shortcut=System.getenv("MCVR_HOME_INSTANCE");
  if(!Boolean.getBoolean("ps5.launcher.resume")){
   String request=ProsperoTile.consumeRequest(ProsperoTile.HOME,current.library,System.currentTimeMillis());
   synchronized(current){
    if(standalone!=null){
     if(storage.root().equals(ProsperoTile.SHARED))current.startTile(standalone);
     else current.tileFailed("shared library unavailable");
    }else if(shortcut!=null)current.startTile(shortcut);
    else if(request!=null){
     current.startTile(request);
     current.tileConfirm=current.tilePlan!=null;
     System.err.println("MCVR_HOME result=CONFIRM_REQUEST");
    }
   }
  }
  try{if(!menu.show()){current.cancel();throw new IllegalStateException("Launcher display handoff failed;game not started");}}finally{synchronized(current){current.migrationClosed=true;current.stopWeb();}}
  synchronized(current){if(!current.launch)throw new IllegalStateException("No launch selected");}
  return horizonSelected()?new String[0]:current.arguments(null,null);
 }
 static String selectedInstanceId(){return current.detail.id;}
 private ProsperoFailure.Report lastFailure;
 private static final int STORAGE_PAGE=18;
 private ProsperoLibraryUsage usage;
 private boolean confirmingCleanup;
 private void storageScan(boolean clean){
  var preview=usage;
  usage=null;confirmingCleanup=false;row=0;
  completed=0;total=1;
  message=clean?"Removing unused downloads…":"Measuring storage…";
  runTask("STORAGE",attempt->{
   long removed=clean?preview.clean(library,cacheRoot,()->cancelled(attempt)):0;
   var result=ProsperoLibraryUsage.scan(library,cacheRoot,()->cancelled(attempt));
   synchronized(this){
    if(cancelled(attempt))return;
    usage=result;message=clean?"Removed "+ProsperoLibraryUsage.size(removed)+" of unused downloads.":"";
    if(clean)feedback("success");
    cached=null;
   }
  });
 }
 private void storageInput(int b){
  if((b&0x2000)!=0){
   if(busy){cancel();message="Storage scan stopped.";}
   if(confirmingCleanup){confirmingCleanup=false;row=0;}
   else{usage=null;page=2;row=9;message="";}
   return;
  }
  if(busy)return;
  boolean available=usage!=null&&usage.reclaimable>0;
  if((b&0x90)!=0)row=0;
  if((b&0x60)!=0&&available)row=1;
  if((b&0x4000)==0)return;
  if(row==0){
   if(confirmingCleanup)confirmingCleanup=false;
   else storageScan(false);
  }else if(available){
   if(confirmingCleanup)storageScan(true);
   else{confirmingCleanup=true;row=0;message="";}
  }
 }
 private void settingsInput(int direction,boolean confirm)throws Exception {
  var settings=library.settings();
  switch(row){
   case 0->{if(confirm)dropdown(3,settings.resolution);return;}
   case 1->{if(confirm){dropdown(4,settings.workers-1);return;}settings.workers=Math.clamp(settings.workers+direction,1,6);}
   case 2->settings.reducedMotion=!settings.reducedMotion;
   case 3->{settings.snapshots=!settings.snapshots;versions=List.of();}
   case 4->settings.showIntro=!settings.showIntro;
   case SETTINGS_CONTROLS->{if(confirm){controlsFromInstance=false;page=13;row=0;listFirst=0;}return;}
   case 6->{if(confirm)dropdown(8,settings.theme);return;}
   case 7->{if(confirm)dropdown(5,settings.background-1);return;}
   case 8->settings.vibration=!settings.vibration;
   case 11->{if(confirm)refreshLossless();return;}
   case 10->{if(confirm&&heap!=null)dropdown(MEMORY_PICKER,heap.selected);return;}
   case 9->{if(confirm&&!busy){page=STORAGE_PAGE;storageScan(false);}return;}
   default->{return;}
  }
  library.save();
 }
 public static synchronized boolean saveMinigames(){return current.library.keepMatches();}
 public static synchronized void saveMinigames(boolean keep)throws Exception{current.library.keepMatches(keep);}
 public static synchronized String createCouchGame(String id)throws Exception{
  var instance=current.detail;
  if(instance==null||!instance.couch)throw new IllegalStateException("Couch instance required");
  return new ProsperoPacks(selectedWork(),instance.version,()->false,new ProsperoDownloads()).createGameFolder(id,saveMinigames());
 }
 public static synchronized String createCouchGame(String id,String map,int[] values)throws Exception{
  return createCouchGame(id,map,values,"");
 }
 public static synchronized String createCouchGame(String id,String map,int[] values,String seed)throws Exception{
  var instance=current.detail;
  if(instance==null||!instance.couch)throw new IllegalStateException("Couch instance required");
  return new ProsperoPacks(selectedWork(),instance.version,()->false,new ProsperoDownloads()).configured(id,map,values,saveMinigames(),seed);
 }
 static void prepareCouch()throws java.io.IOException{
  if(current.detail.hasOrganizer()&&current.detail.organizer==0)
   ProsperoVR.addMod(Path.of("/app0/assets/java25/ports/organiz-inventory.jar"));
  System.clearProperty("mcvr.discord.host");
  System.clearProperty("mcvr.playit.path");
  if(ProsperoLibrary.supportsLan(current.detail)){
   // The integrated server port fallback also applies to local-only LAN games.
   ProsperoVR.addMod(Path.of("/app0/assets/java25/ports/mcvr-playit.jar"));
   if(current.library.shareEnabled(current.detail)){
    System.setProperty("mcvr.playit.path",current.library.shareKey().toString());
    if(!current.offlineLaunch&&current.library.announces(current.discordHostId()))
     System.setProperty("mcvr.discord.host",current.session.name);
   }
  }
  if(!current.detail.couch)return;
  System.setProperty("mcvr.minigames","true");
  current.publishSeats();
  ProsperoVR.prepareCouch(Path.of("/app0/assets/java25/ports/couchcraft-mcvr.jar"),current.detail.hybrid);
  try{
   new ProsperoGuestAccounts(current.library,current.detail).publishNames(current.session==null?"":current.session.id);
  }catch(Exception unavailable){System.err.println("PS5_COUCH guest account labels unavailable");}
 }
 static String prepareVR()throws Exception{
  var instance=current.detail;
  return ProsperoVR.prepare(instance.psvr2||instance.hybrid,instance.version,instance.loader,selectedWork(),
      Path.of("/app0/assets/java25/ports/vivecraft-psvr2.jar"));
 }
 static String prepareControlifyKeyboard()throws java.io.IOException{if(current.detail.couch)return "SKIPPED_COUCH";if(current.detail.psvr2)return "SKIPPED_PSVR2";return ProsperoControlifyKeyboard.prepare(selectedWork(),current.detail.version,current.detail.loader,
     Path.of("/app0/assets/java25/ports/prosperocraft-controlify-keyboard.jar"));}
 static String selectedRenderSize(){int[]size=ProsperoLibrary.RESOLUTIONS[current.library.settings().resolution];return size[0]+"x"+size[1];}
 static Path selectedWork(){return current.library.game(current.detail);}
 static String inputExtras(){return ProsperoInput.hint(current.library.settings().inputExtras);}
 private String bindingLabel(int index){
  var settings=library.settings();
  return switch(index){
   case 0->"Restore default controller bindings";
   case 1->"Menu keyboard  :  "+ProsperoInput.KEYBOARD.get(settings.inputExtras[0]);
   case 2,3->(index==2?"Left":"Right")+" touchpad click  :  "+ProsperoInput.label(settings.inputExtras[index-1]);
   case 4,5->(index==4?"Left":"Right")+" touchpad double-click  :  "+ProsperoInput.label(settings.inputExtras[index-1]);
   default->ProsperoInput.ACTIONS[index+2]+"  :  "+ProsperoInput.label(settings.controllerKeys[index+2]);
  };
 }
 private void editBinding()throws Exception{
  var settings=library.settings();
  if(row==0){
   var keys=settings.controllerKeys;var extra=settings.inputExtras;
   settings.controllerKeys=ProsperoInput.DEFAULT.clone();settings.inputExtras=new int[5];
   try{library.save();}catch(Exception failed){settings.controllerKeys=keys;settings.inputExtras=extra;throw failed;}
   message="Default controller bindings restored.";
  }else if(row==1)dropdown(KEYBOARD_PICKER,settings.inputExtras[0]);
  else{
   bindingIndex=row<6?row-1:row+2;
   int key=(row<6?settings.inputExtras:settings.controllerKeys)[bindingIndex];
   dropdown(7,Math.max(0,ProsperoInput.CODES.indexOf(key)));
  }
 }
 static String controllerBindings(){return ProsperoInput.hint(current.library.settings().controllerKeys);}
 static ClassLoader gameLoader(){return current.loader;}
 static String launchIdentity(){
  var instance=current.detail;
  String identity="PS5_LAUNCH game="+instance.version+" loader="+instance.loader+" window="+current.receipt.window+" development_test="+developmentTest(instance.version,instance.loader);
  if("fabric".equals(instance.loader))identity+=" fabric_loader="+current.fabricLoaderVersion;
  return identity;
 }
 static boolean observeSelectedDiagnostics(){
  var instance=current.detail;
  return observeDiagnostics(instance.version,instance.loader);
 }
 static boolean observeDiagnostics(String version,String loader){
  return (("26.1.2".equals(version)||"1.21.4".equals(version)||"1.21.2".equals(version))&&"fabric".equals(loader)&&Boolean.getBoolean("ps5.world2612Observer"))||
    ("26.3".equals(version)&&Boolean.getBoolean("ps5.save263Observer"))||
    ("26.1".equals(version)&&"fabric".equals(loader)&&Boolean.getBoolean("ps5.fabric261Observer"));
 }
 static boolean selected121(){return current.receipt!=null&&ProsperoVersions.release121(current.receipt.version);}
 static boolean selected121Fabric(){return selected121()&&"fabric".equals(current.detail.loader);}
 static boolean selected121Controlify()throws Exception{
  return selected121Fabric()&&current.modrinth.hasControlify(selectedWork());
 }
 static boolean selectedNeo211(){return current.neo!=null&&"1.21.1".equals(current.detail.version);}
 static String[] selectedShutdownAccessors()throws java.io.IOException{
  // NeoForge has named Minecraft methods, but SDL still belongs to the
  // launcher, just like the other LWJGL 3.3.3 clients.
  if(selectedNeo211())return new String[]{"net.minecraft.client.Minecraft","getInstance","isRunning"};
  return selected121()?Prospero121.shutdownAccessors(current.receipt.version):null;
 }
 static String gameMain(){if(current.neo!=null)return current.neo.p.main();return "fabric".equals(current.detail.loader)?ProsperoFabric.MAIN:"net.minecraft.client.main.Main";}
 static ClassLoader runningGameLoader(){return current.neo!=null||"fabric".equals(current.detail.loader)?Thread.currentThread().getContextClassLoader():gameLoader();}
 static boolean observeLegacy121Frames(){
  if (!"01.000.296".equals(ProsperoBuild.VERSION) && !"01.000.297".equals(ProsperoBuild.VERSION) &&
      !"01.000.298".equals(ProsperoBuild.VERSION) && !"01.000.299".equals(ProsperoBuild.VERSION) &&
      !"01.000.300".equals(ProsperoBuild.VERSION) && !"01.000.301".equals(ProsperoBuild.VERSION) &&
      !"01.000.302".equals(ProsperoBuild.VERSION) && !"01.000.303".equals(ProsperoBuild.VERSION) &&
      !"01.000.304".equals(ProsperoBuild.VERSION)&&!"01.000.305".equals(ProsperoBuild.VERSION)&&!"01.000.306".equals(ProsperoBuild.VERSION)&&!"01.000.307".equals(ProsperoBuild.VERSION)&&!"01.000.308".equals(ProsperoBuild.VERSION)&&!"01.000.309".equals(ProsperoBuild.VERSION)&&!"01.000.310".equals(ProsperoBuild.VERSION)&&!"01.000.311".equals(ProsperoBuild.VERSION)&&!"01.000.312".equals(ProsperoBuild.VERSION)&&!"01.000.313".equals(ProsperoBuild.VERSION)&&!"01.000.314".equals(ProsperoBuild.VERSION)&&!"01.000.315".equals(ProsperoBuild.VERSION)&&!"01.000.316".equals(ProsperoBuild.VERSION)&&!"01.000.317".equals(ProsperoBuild.VERSION)&&!("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)||"01.000.339".equals(ProsperoBuild.VERSION)||"01.000.340".equals(ProsperoBuild.VERSION)||"01.000.341".equals(ProsperoBuild.VERSION))) return false;
  return selectedLegacy121();
 }
 static boolean selectedLegacy121(){
  String version = current.detail.version;
  return "1.21".equals(version) || "1.21.1".equals(version);
 }
 static boolean quietGameplayCompilerLog(){
  if (observeLegacy121Frames()) return true;
  return ("01.000.282".equals(ProsperoBuild.VERSION)||"01.000.283".equals(ProsperoBuild.VERSION)
      ||"01.000.284".equals(ProsperoBuild.VERSION)||"01.000.285".equals(ProsperoBuild.VERSION)
        ||"01.000.286".equals(ProsperoBuild.VERSION)||"01.000.287".equals(ProsperoBuild.VERSION)||"01.000.288".equals(ProsperoBuild.VERSION)
        ||"01.000.302".equals(ProsperoBuild.VERSION)||"01.000.303".equals(ProsperoBuild.VERSION)||"01.000.304".equals(ProsperoBuild.VERSION)||"01.000.305".equals(ProsperoBuild.VERSION)||"01.000.306".equals(ProsperoBuild.VERSION)||"01.000.307".equals(ProsperoBuild.VERSION)||"01.000.308".equals(ProsperoBuild.VERSION)||"01.000.309".equals(ProsperoBuild.VERSION)||"01.000.310".equals(ProsperoBuild.VERSION)||"01.000.311".equals(ProsperoBuild.VERSION)||"01.000.312".equals(ProsperoBuild.VERSION)||"01.000.313".equals(ProsperoBuild.VERSION)||"01.000.314".equals(ProsperoBuild.VERSION)||"01.000.315".equals(ProsperoBuild.VERSION)||"01.000.316".equals(ProsperoBuild.VERSION)||"01.000.317".equals(ProsperoBuild.VERSION)||("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)||"01.000.339".equals(ProsperoBuild.VERSION)||"01.000.340".equals(ProsperoBuild.VERSION)||"01.000.341".equals(ProsperoBuild.VERSION)))
      &&"26.3".equals(current.detail.version)&&"fabric".equals(current.detail.loader);
 }
 static boolean observeFabric263Stalls(){
  return !observeLegacy121Frames() && quietGameplayCompilerLog() && !"01.000.282".equals(ProsperoBuild.VERSION);
 }
 static void configureGameLaunch()throws Exception{if(current.neo!=null)current.neo.configure(current.loader);if("fabric".equals(current.detail.loader))ProsperoFabric.configure(current.loader,current.cacheRoot.resolve("versions/"+current.detail.version+"/client.jar"),current.detail.version);}
 static boolean residentJnaPath(String path){return path.endsWith("/jna-5.19.1.jar")||path.endsWith("/jna-5.19.1-mojang.jar");}
 static boolean selectedResidentJna(){return current.receipt!=null&&(selected121()||current.receipt.classpath.stream().anyMatch(ProsperoLauncher::residentJnaPath));}
 static boolean verifySelected()throws Exception{current.installer.verify(current.receipt);return true;}
 public static String[] nativeTick(int buttons){return current.tick(buttons);}
 synchronized void cancel(){generation++;code="";uri="";claimUrl="";if(worker!=null&&worker.isAlive()){worker.interrupt();busy=true;task="STOPPING";}else{busy=false;task="";}cached=null;}
 private static final int WORLD_RESTORE=20;
 private List<ProsperoWorlds.Entry> worlds=List.of();
 private final Map<Path,String> worldSizes=new HashMap<>();
 private int worldFirst,worldSelected;
 private volatile boolean worldCancel;
 private volatile int sizeEpoch;
 private enum WorldPane { SAVES, GAMES, BROWSE, INSTALLED }
 private WorldPane worldPane=WorldPane.SAVES;
 private final Map<String,String> gameIcons=new HashMap<>();
 private static String gameIcon(String resource){
  try(var stream=ProsperoLauncher.class.getResourceAsStream(resource)){
   if(stream==null)return "";
   try(var zip=new java.util.zip.ZipInputStream(stream)){
    for(var e=zip.getNextEntry();e!=null;e=zip.getNextEntry()){
     if("pack.png".equals(e.getName()))return ProsperoContentImages.decode(zip.readNBytes(1048577));
    }
   }
  }catch(Exception ignored){}
  return "";
 }
 private int packCursor,packPage,packTotal,mapChoice;
 private boolean packConfirm;
 private String packQuery="";
 private List<ProsperoPacks.Preset> games=List.of();
 private List<ProsperoModrinth.Hit> packHits=List.of();
 private List<ProsperoPacks.Pack> worldPacks=List.of();
 private int panelCount(){
  return switch(worldPane){
   case GAMES->games.size();case BROWSE->packHits.size();case INSTALLED->worldPacks.size();default->0;
  };
 }
 private List<ProsperoPacks.World> maps(){
  return games.isEmpty()?List.of():ProsperoPacks.maps(games.get(packCursor).id());
 }
 private void selectPanel(int index){
  if(worldPane==WorldPane.GAMES)mapChoice=0;
  packConfirm=false;
  packCursor=Math.clamp(index,0,Math.max(0,panelCount()-1));row=packCursor%7;
 }
 private void openGames(){
  sizeEpoch++;worldPane=WorldPane.GAMES;mapChoice=0;
  games=ProsperoPacks.GAMES.stream().filter(g->g.version().equals(detail.version)).toList();
  selectPanel(0);message=games.isEmpty()?"Choose a Minecraft 26.3 instance to play minigames.":"";
 }
 private void openPacks(boolean installed,int requested){
  if(worlds.isEmpty()){message="Create or import a world first.";return;}
  sizeEpoch++;worldCancel=false;
  var target=worlds.get(worldSelected);
  var pane=installed?WorldPane.INSTALLED:WorldPane.BROWSE;
  worldPane=pane;packHits=List.of();worldPacks=List.of();packPage=requested;packTotal=0;
  selectPanel(0);String query=packQuery;
  message=installed?"Reading data packs...":"Searching Modrinth for Minecraft "+detail.version+"...";
  runTask("WORLDS",attempt->{
   var packs=packManager(attempt);
   var results=installed?null:packs.search(query,requested);
   List<ProsperoPacks.Pack> local=installed?packs.list(target):List.of();
   synchronized(this){
    if(cancelled(attempt))return;
    if(worldCancel){message="Cancelled.";return;}
    if(results!=null){packHits=results.hits();packTotal=results.total();}
    worldPacks=local;selectPanel(0);
    message=panelCount()!=0?"":installed?"No data packs installed for this world.":"No results for this version. Try another search.";
   }
  });
 }
 private ProsperoPacks packManager(int attempt){
  return new ProsperoPacks(library.game(detail),detail.version,()->worldCancel||cancelled(attempt),
    installSource==null?modrinth.download:new ProsperoDownloads(installSource));
 }
 private void applyWorldChoice(){
  if(panelCount()==0)return;
  var pane=worldPane;
  int index=packCursor;
  boolean creating=pane==WorldPane.GAMES;
  boolean keep=!detail.couch||library.keepMatches();
  var included=creating?maps():List.<ProsperoPacks.World>of();
  String selectedMap=creating&&mapChoice<included.size()?included.get(mapChoice).id():null;
  var target=creating?(selectedMap!=null?null:worlds.get(mapChoice-included.size())):worlds.get(worldSelected);
  packConfirm=false;worldCancel=false;sizeEpoch++;
  message=creating?"Preparing a new minigame world...":"Checking pack and backing up "+target.name()+"...";
  runTask("WORLDS",attempt->{
   var packs=packManager(attempt);
   String created=null;
   if(creating)created=selectedMap==null?packs.create(games.get(index).id(),target,keep):packs.createMap(games.get(index).id(),selectedMap,keep);
   else if(pane==WorldPane.BROWSE){
    Path game=library.game(detail);
    ProsperoDownloads.noLinks(game);
    Path file=Files.createTempFile(game.getParent(),".pack-download-",".zip");
    try{packs.download(target,packHits.get(index).id(),file);}
    finally{Files.deleteIfExists(file);}
   }else{
    var item=worldPacks.get(index);packs.toggle(target,item.id(),!item.enabled());
   }
   var entries=new ProsperoWorlds(library.game(detail)).list();
   List<ProsperoPacks.Pack> local=creating?List.of():packs.list(target);
   synchronized(this){
    if(cancelled(attempt))return;
    worlds=entries;worldSelected=0;
    for(int i=0;i<entries.size();i++){
     var e=entries.get(i);
     if(creating?e.name().equals(created):e.path().equals(target.path())){worldSelected=i;break;}
    }
    worldFirst=worldSelected/7*7;
    if(creating){
     worldPane=WorldPane.SAVES;row=worldSelected-worldFirst;
     message="Created "+created+". Open it in Singleplayer. P1 holds D-pad Right to start.";
    }else{
     worldPane=WorldPane.INSTALLED;worldPacks=local;selectPanel(pane==WorldPane.BROWSE?0:index);
     worldSizes.remove(target.path());
     message="Saved a backup and updated "+target.name()+". Changes apply next load.";
    }
   }
  });
 }
 private void panelInput(int b)throws Exception{
  if((b&0x2000)!=0){
   if(packConfirm){packConfirm=false;message="";return;}
   worldPane=WorldPane.SAVES;row=worlds.isEmpty()?26:worldSelected-worldFirst;message="";return;
  }
  if((b&0x4000)!=0){
   if(panelCount()==0)return;
   if(packConfirm)applyWorldChoice();else{packConfirm=true;message="X to confirm. Circle to cancel.";}
   return;
  }
  packConfirm=false;message="";
  int step=(b&0x10)!=0?-1:(b&0x40)!=0?1:0;
  if(step!=0){selectPanel(packCursor+step);return;}
  int delta=(b&(0x80|0x400))!=0?-1:(b&(0x20|0x800))!=0?1:0;
  if(worldPane==WorldPane.GAMES){
   if((b&0x8000)!=0&&detail.couch)library.keepMatches(!library.keepMatches());
   int choices=maps().size()+(maps().stream().anyMatch(w->w.map()==null)?worlds.size():0);
   if(choices>0)mapChoice=Math.floorMod(mapChoice+delta,choices);
   return;
  }
  if((b&0x1000)!=0){
   beginName(19);keyboard=originalText=packQuery;return;
  }
  if((b&0x8000)!=0){openPacks(worldPane==WorldPane.BROWSE,packPage);return;}
  if(worldPane==WorldPane.BROWSE&&delta!=0){
   int next=packPage+delta;
   if(next>=0&&next<=500&&next*ProsperoPacks.PAGE<packTotal)openPacks(false,next);
  }
 }
 private void panelState(String[] f){
  boolean creating=worldPane==WorldPane.GAMES,installed=worldPane==WorldPane.INSTALLED;
  f[82]=worldPane.name();f[83]=creating?"Minigames":installed?"Installed data packs":"Modrinth data packs";
  f[85]=creating?detail.name:worlds.get(worldSelected).name();
  f[86]=creating?(maps().isEmpty()?"No maps":mapChoice<maps().size()?maps().get(mapChoice).title():"Copy of "+worlds.get(mapChoice-maps().size()).name()):"Minecraft "+detail.version;
  boolean keepGame=!detail.couch||library.keepMatches();
  f[87]=creating?(keepGame?"Keep this world after the match.":"Delete the new copy after the match. Originals are kept."):installed?"Only this save is affected.":"Only matching data packs are listed.";
  f[88]=creating?"Create world":installed?"Toggle pack":"Install pack";
  f[89]=creating?"P1 holds D-pad Right to start.":"Automatic backup before changes.";
  f[90]=packConfirm?"CONFIRM":"";
  f[91]=creating?(!detail.couch?"":keepGame?"Save all minigames: ON":"Save all minigames: OFF"):installed?"Browse Modrinth":"Installed";
  f[92]=creating?"Copy a clean map or generate terrain.":installed?"Changes apply on next load":(packQuery.isEmpty()?"Popular":packQuery)+"   /   Page "+(packPage+1)+" of "+Math.max(1,(packTotal+ProsperoPacks.PAGE-1)/ProsperoPacks.PAGE);
  f[7]=busy?"CIRCLE  Cancel":packConfirm?"X  Confirm     CIRCLE  Cancel":creating?"UP / DOWN  Game    LEFT / RIGHT  Map    X  Create    CIRCLE  Back":"X  Select     TRIANGLE  Search     SQUARE  "+f[91]+"     L1 / R1  Pages     CIRCLE  Back";
  int first=packCursor/7*7;
  f[84]=""+(packCursor-first);f[93]=""+Math.min(7,panelCount()-first);
  for(int i=first;i<Math.min(first+7,panelCount());i++){
   int pos=32+i-first;
   if(creating){
    var preset=games.get(i);f[pos]=preset.title();
    int slot=i-first;
    f[slot<6?96+slot:125]=gameIcons.computeIfAbsent(preset.resource(),ProsperoLauncher::gameIcon);
    f[pos+10]=ProsperoPacks.hint(preset.id());
    if(i==packCursor&&mapChoice<maps().size()&&maps().get(mapChoice).map()!=null)f[86]=(maps().get(mapChoice).map().url().startsWith("bundled:")?"Included: ":"Download: ")+maps().get(mapChoice).title();
   }else if(installed){
    var item=worldPacks.get(i);f[pos]=item.name();f[pos+10]=item.enabled()?"Enabled":"Disabled";
    if(i==packCursor)f[88]=item.enabled()?"Disable pack":"Enable pack";
   }else{
    var hit=packHits.get(i);f[pos]=hit.title();f[pos+10]=hit.description().replaceAll("[\\p{Cntrl}]"," ");
   }
  }
 }
 private boolean inWorlds(){return page==19||page==6&&keyboardReturn==19||page==10&&dropdownReturn==19;}
 private void worldTask(ProsperoWorlds.Action action,Path backup){
  if(busy||webMutating||migrationWorker!=null){message="Wait for storage tasks to finish.";return;}
  var manager=new ProsperoWorlds(library.game(detail));
  var selectedWorld=action==null?null:worlds.get(worldSelected);
  String label=keyboard;
  page=19;worldPane=WorldPane.SAVES;packConfirm=false;worldCancel=false;int epoch=++sizeEpoch;
  message=action==null?"Reading worlds...":"Saving changes... Circle to cancel";
  runTask("WORLDS",attempt->{
   Path target=action==null?null:manager.apply(selectedWorld,action,label,backup,()->worldCancel||cancelled(attempt));
   var entries=manager.list();
   synchronized(this){
    if(cancelled(attempt))return;
    worlds=entries;worldSizes.clear();worldSelected=0;
    for(int i=0;i<entries.size();i++)if(entries.get(i).path().equals(target))worldSelected=i;
    worldFirst=worldSelected/7*7;row=worlds.isEmpty()?26:worldSelected-worldFirst;
    message=action==null?"":switch(action){
     case BACKUP->"Backup verified.";case RESTORE->"Restored as a new world.";
     case RENAME->"World renamed.";case DUPLICATE->"Independent copy created.";};
    cached=null;
   }
   Thread scan=new Thread(()->{
    for(var entry:entries){
     if(sizeEpoch!=epoch)return;
     try{
      String size=ProsperoWorlds.size(entry.path(),()->sizeEpoch!=epoch);
      synchronized(this){if(sizeEpoch==epoch){worldSizes.put(entry.path(),size);cached=null;}}
     }catch(java.io.IOException ignored){}
    }
   },"World sizes");
   scan.setDaemon(true);scan.start();
  });
 }
 private void worldInput(int b)throws Exception{
  if(busy){if((b&0x2000)!=0){worldCancel=true;message="Cancelling...";}return;}
  if(worldPane!=WorldPane.SAVES){panelInput(b);return;}
  if((b&0x8000)!=0){openGames();return;}
  if((b&8)!=0){packQuery="";openPacks(false,0);return;}
  if((b&0x2000)!=0){
   if(row>=22&&!worlds.isEmpty())row=worldSelected-worldFirst;
   else{sizeEpoch++;page=5;row=9;message="";worlds=List.of();}
   return;
  }
  if((b&0x1000)!=0){
   sizeEpoch++;
   openWeb(worlds.isEmpty()?"new":ProsperoWeb.worldId(worlds.get(worldSelected).path()));
   return;
  }
  if(worlds.isEmpty()){
   if((b&0x4000)!=0)openGames();
   return;
  }
  int step=(b&0x10)!=0?-1:(b&0x40)!=0?1:0;
  if(row<22){
   worldSelected=Math.clamp(worldSelected+step,0,worlds.size()-1);
   worldFirst=worldSelected/7*7;
   row=(b&0x4020)!=0?22:worldSelected-worldFirst;
   return;
  }
  row=Math.clamp(row+step,22,27);
  if((b&0x80)!=0){row=worldSelected-worldFirst;return;}
  if((b&0x4000)==0)return;
  var entry=worlds.get(worldSelected);
  switch(row){
   case 26->openGames();
   case 27->{packQuery="";openPacks(false,0);}
   case 22->{beginName(19);keyboard=originalText=entry.name();}
   case 23->worldTask(ProsperoWorlds.Action.DUPLICATE,null);
   case 24->worldTask(ProsperoWorlds.Action.BACKUP,null);
   case 25->{if(entry.backups().isEmpty())message="Back up this world first.";else dropdown(WORLD_RESTORE,0);}
  }
 }
 private static String diagnosticReason(Exception failure){
  String reason=String.valueOf(failure.getMessage()).toLowerCase(Locale.ROOT);
  for(String category:List.of("timeout","dependency","dependencies","sodium","incompatible","version","disabled","network","http","graphics","storage"))
   if(reason.contains(category))return category;
  return "other";
 }
 private void runTask(String kind,Job job){if(busy){message="A task is running. Circle cancels it.";return;}busy=true;task=kind;migrationEpoch++;int attempt=++generation;worker=new Thread(()->{try{job.run(attempt);}catch(Exception failure){synchronized(this){if(generation==attempt){message=failure instanceof ProsperoAuth.Failure?failure.getMessage():friendly(failure);feedback("error");System.err.println("PS5_LAUNCHER task="+kind+" result=FAILED storageCode="+(failure instanceof java.io.IOException io?ProsperoStorage.code(io):"NONE")+" type="+failure.getClass().getSimpleName()+" reason="+diagnosticReason(failure));}}}finally{synchronized(this){if(generation==attempt||worker==Thread.currentThread()){busy=false;task="";code="";uri="";cached=null;}}}},"ProsperoCraft "+kind);worker.setDaemon(true);worker.start();}
 interface Job{void run(int attempt)throws Exception;}
 private static String friendly(Exception error){
  if(error instanceof ProsperoWorlds.Problem||error instanceof ProsperoGuestAccounts.Problem)return error.getMessage();
  var reason=ProsperoFailure.exception(error);
  if(reason!=ProsperoFailure.Reason.UNKNOWN&&reason!=ProsperoFailure.Reason.SPACE)return reason.title+". "+reason.action;
  if(error instanceof java.io.IOException io&&java.util.Set.of("ENOSPC","QUOTA").contains(ProsperoStorage.code(io)))return "App storage is full. Free space in this app, or refresh the loader metadata and relaunch to apply its storage request.";if(error instanceof IllegalArgumentException)return "Use1-40 letters, numbers, spaces or ._()!+-";if(error instanceof java.io.IOException)return error.getMessage()==null?"Storage or download error. Retry when ready.":error.getMessage();return "This action could not finish. Your worlds are kept. Try again.";}
 private synchronized boolean cancelled(int attempt){return attempt!=generation;}
 private String defaultName(String version){String base=draftLoaderLabel()+" "+version;if(base.length()>34)base=base.substring(0,34);String name=base;int n=2;var existing=library.instances().stream().map(i->i.name).toList();while(existing.contains(name))name=base+" ("+(n++)+")";return name;}
 private void catalog(){message="Getting available Minecraft versions";runTask("CATALOG",attempt->{var result=installer.catalog(library.settings().snapshots,()->cancelled(attempt));synchronized(this){if(!cancelled(attempt)){versions=result;versionChoice=0;if(draftName.isEmpty()&&!versions.isEmpty())draftName=defaultName(versions.get(0).id());message="Choose a version, name and icon.";cached=null;}}});}
 private ProsperoAuth.View accountView(int attempt){return new ProsperoAuth.View(){public void stage(String text){synchronized(ProsperoLauncher.this){if(!cancelled(attempt)){message=text;cached=null;}}}public void code(String value,String address){synchronized(ProsperoLauncher.this){if(!cancelled(attempt)){code=value;uri=address;cached=null;}}}};}
 private void acceptAccount(ProsperoAuth.Session result,int attempt)throws Exception {acceptAccount(result,attempt,true);}
 private void acceptAccount(ProsperoAuth.Session result,int attempt,boolean interactive)throws Exception {
  synchronized(this){if(cancelled(attempt))return;if(interactive&&localProfileSelected())library.localProfile(library.settings().localPlayer,false);session=result;avatar="";if(interactive&&page!=7)selectTab(0);code="";uri="";message="Connected. Owned Minecraft Java is ready to play.";feedback("success");cached=null;try{accounts.save(auth.refreshCredential(result));}catch(Exception storage){message="Connected. Account could not be saved on this console.";}}
  String face="";try{face=ProsperoAvatar.fetch(auth.skin(result));if(face.isEmpty()&&auth.skin(result).isEmpty())face=ProsperoAvatar.defaultFace(library.root,result.id);}catch(Exception unavailable){}
  synchronized(this){if(!cancelled(attempt)&&session==result){avatar=face;cached=null;}}
 }
 private boolean localProfileSelected(){return ProsperoChannel.tempGameTest()&&library.settings().localProfile;}
 private void editLocalProfile(){
  keyboardReturn=3;page=6;keyboard=library.settings().localPlayer;originalText=keyboard;key=0;
 }
 private void chooseLocalProfile()throws Exception {
  if(library.settings().localPlayer.isEmpty()){editLocalProfile();return;}
  library.localProfile(library.settings().localPlayer,true);
  message="Offline profile selected. Singleplayer and offline-mode servers are available.";
 }
 private void microsoftAccount()throws Exception {
  if(localProfileSelected()){
   if(session==null||!session.valid(System.currentTimeMillis())){signIn();return;}
   library.localProfile(library.settings().localPlayer,false);
   message="Microsoft account selected.";return;
  }
  if(session==null){signIn();return;}
  cancel();disarmGuest();session=null;avatar="";accounts.clear();message="Signed out. Saved account removed from this console.";
 }
 private void restoreAccount(){runTask("ACCOUNT",attempt->{String refresh;try{refresh=accounts.load();}catch(ProsperoAccountStore.SignInRequired changedApp){synchronized(this){if(!cancelled(attempt)){message=changedApp.getMessage();cached=null;}}return;}if(refresh.isEmpty())return;try{acceptAccount(auth.resume(refresh,accountView(attempt),()->cancelled(attempt)),attempt,false);}catch(ProsperoAuth.Failure failure){if(failure.code.equals("DECLINED")||failure.code.equals("REGISTRATION"))accounts.clear();throw failure;}});}
 private void signIn(){if(busy)return;message="Connecting to Microsoft";runTask("AUTH",attempt->acceptAccount(auth.signIn(accountView(attempt),()->cancelled(attempt)),attempt));}

 private boolean horizonLinked(){return detail!=null&&detail.horizon()&&detail.horizonAccount!=null&&!detail.horizonAccount.isEmpty();}
 private void toggleHorizonAccount()throws Exception{
  if(!horizonLinked()&&(session==null||localProfileSelected()||!session.valid(System.currentTimeMillis()))){
   message="Select a signed-in Microsoft account in Accounts first.";feedback("error");return;
  }
  String before=detail.horizonAccount;
  detail.horizonAccount=horizonLinked()?"":session.id;
  try{library.save();}catch(Exception failed){detail.horizonAccount=before;throw failed;}
  message=horizonLinked()?"MCVR login enabled for "+session.name+".":"Use an existing Horizon profile.";
 }
 private static final int HORIZON_CONTENT=157;
 private ProsperoHorizon.Content rustContent;
 private boolean controlsFromInstance;
 private void resumeHorizon(){
  try{
   var origin=ProsperoHorizon.consume("origin").split("\n",-1);
   String result=ProsperoHorizon.consume("result");
   if(origin.length!=3)return;
   for(var instance:library.instances())if(instance.horizon()&&instance.id.equals(origin[0])){
    detail=instance;selected=library.instances().indexOf(instance);page=4;top=false;row=0;cached=null;
    int from=switch(origin[1]){case "mods"->2;case "shaders"->3;case "packs"->4;case "servers"->7;case "skins"->8;case "worlds"->9;case "settings"->10;default->-1;};
    if(from>=0){
     page=from==10?4:5;row=from==10?3:from;
     rustContent=new ProsperoHorizon.Content(origin[1],origin[2]);
     dropdown(HORIZON_CONTENT,0);
    }
    if(!result.isEmpty())message=result;
    return;
   }
  }catch(Exception ex){message="Could not restore the Horizon screen. Open Instance settings.";}
 }
 private void horizonMenu(String category)throws Exception{
  if(horizonLinked()&&(session==null||localProfileSelected()||!session.id.equalsIgnoreCase(detail.horizonAccount))){
   message="Select the linked Microsoft account first.";return;
  }
  rustContent=new ProsperoHorizon.Content(category,horizonLinked()?session.name:"");
  dropdown(HORIZON_CONTENT,0);
  message="Refresh to load the list. Changes apply on Play or Apply.";
 }
 private void openHorizon(String action){openHorizon(action,"","");}
 private void openHorizon(String action,String target,String category){
   if(detail==null||!detail.horizon()||busy||webMutating)return;
   try{
    verifyHorizon(Path.of("/app0"));
    library.ready(detail,true);
    message="Horizon is ready.";
    if(action!=null){
     if(horizonLinked()){
      if(session==null||localProfileSelected()||!session.id.equalsIgnoreCase(detail.horizonAccount)){
       message="Select the linked Microsoft account or switch MCVR login off.";return;
      }
      try{ProsperoHorizon.prepare(ProsperoHorizon.HOME,ProsperoHorizon.marker(),session,System.currentTimeMillis());}
      catch(ProsperoHorizon.Refused denied){message=denied.getMessage();return;}
      catch(Exception unavailable){message="Cannot share login securely. Check /data access or switch MCVR login off.";return;}
     }
     ProsperoHorizon.request(action,horizonLinked()?session.name:"",target,detail.id,category);
     launch=true;
    }
   }catch(Exception ex){message=ex.getMessage();feedback("error");}
 }
 private void install(boolean play){if(detail==null||busy)return;
  if(detail.horizon()){openHorizon(play?"play":null);return;}
  var instance=detail;message="Preparing "+instance.version;completed=0;total=1;runTask("DOWNLOAD",attempt->{
  ProsperoInstall.Version version=versions.stream().filter(v->v.id().equals(instance.version)).findFirst().orElse(null);
  if(version==null)version=installer.catalog(true,()->cancelled(attempt)).stream().filter(v->v.id().equals(instance.version)).findFirst().orElseThrow(()->new java.io.IOException("This version is not in the publisher catalog"));
  var installed=installer.install(version,library.settings().workers,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){completed=done;total=size;long now=System.currentTimeMillis();if(now-lastProgress>100||done==size){message=text;lastProgress=now;cached=null;}}}},()->cancelled(attempt));
  if("neoforge".equals(instance.loader))ensureFabricCache(instance,attempt,false);
  if("fabric".equals(instance.loader))fabric.install(instance.version,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;cached=null;}}},()->cancelled(attempt));
  installDefaultContent(instance,attempt);
  if(play)repairDependencies(instance,attempt,false);
  synchronized(this){if(!cancelled(attempt)){library.ready(instance,true);if(session!=null&&avatar.isEmpty()&&auth.skin(session).isEmpty())try{avatar=ProsperoAvatar.defaultFace(library.root,session.id);}catch(Exception ignored){}message="Download complete. Ready for your next world.";feedback("success");if(play)prepareLaunch(instance,installed);cached=null;}}
 });}
 private ProsperoInstall.Progress refreshProgress(int attempt){return (text,done,size)->{synchronized(this){if(!cancelled(attempt)){task="REFRESH";message=text;completed=done;total=size;cached=null;}}};}
 private void ensureFabricCache(ProsperoLibrary.Instance instance,int attempt,boolean offline)throws Exception {
  if("neoforge".equals(instance.loader)){
   var plan=new ProsperoNeoForge(cacheRoot,instance.version);
   plan.prepare(new ProsperoDownloads(),refreshProgress(attempt),()->cancelled(attempt),offline);
   ProsperoNeoForge.defaults(library.game(instance));
   return;
  }
  if(!"fabric".equals(instance.loader))return;
  try{fabric.verify(fabric.read(instance.version));}catch(java.io.IOException|RuntimeException invalid){
   ProsperoInstall.active(()->cancelled(attempt));if(offline)throw new java.io.IOException("Fabric cache needs repair. Connect online and select Repair download.");
   fabric.install(instance.version,refreshProgress(attempt),()->cancelled(attempt));
  }
 }
 private void refreshCache(){if(detail==null||busy)return;var instance=detail;completed=0;total=1;
  runTask("REFRESH",attempt->{var installed=installer.refresh(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),false);
   ensureFabricCache(instance,attempt,false);
   synchronized(this){if(!cancelled(attempt)){library.ready(instance,true);message="Launch cache refreshed. Worlds and mods kept.";feedback("success");cached=null;}}
  });
 }
 private void duplicateInstance(){
  if(detail==null||busy)return;var original=detail;
  runTask("DUPLICATE",attempt->{var copy=library.duplicate(original,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt));
   synchronized(this){if(!cancelled(attempt)){detail=copy;selected=library.instances().indexOf(copy);page=4;row=0;top=false;message="Created "+copy.name;feedback("success");cached=null;}}
  });
 }
 private void installDefaultContent(ProsperoLibrary.Instance instance,int attempt)throws Exception {
  if(ProsperoVersions.java17(instance.version)||!instance.defaultContentPending||(!instance.psvr2&&ProsperoModrinth.defaultMods(instance.loader).isEmpty()))return;
  try(var checker=fabric.dependencies(instance.version)){
   ProsperoInstall.Progress progress=(text,done,size)->{
    synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}
   };
   if(instance.mcvr()){
    var client=instance.couch?modrinth.forCouch(instance.hybrid):modrinth.forVR();
    client.installPreset(library.game(instance),instance.version,instance.loader,checker,progress,()->cancelled(attempt),false,true);
   }
   else modrinth.installDefaults(library.game(instance),instance.version,instance.loader,checker,progress,()->cancelled(attempt));
  }
  ProsperoInstall.active(()->cancelled(attempt));library.defaultContentInstalled(instance);
 }
 private void repairDependencies(ProsperoLibrary.Instance instance,int attempt,boolean offline)throws Exception {
  if(!"fabric".equals(instance.loader))return;
  var game=library.game(instance);
  ProsperoDependencies.verifyGraphics(modrinth.local(game,ProsperoModrinth.Kind.MOD).stream().filter(file->!file.disabled()).map(file->game.resolve("mods").resolve(file.filename())).toList(),ProsperoGraphics.zink(instance.version,instance.loader),instance.version);
  try(var checker=fabric.dependencies(instance.version)){modrinth.repair(library.game(instance),instance.version,instance.loader,checker,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt),offline);}
 }
 private void prepareLaunch(ProsperoLibrary.Instance instance,ProsperoInstall.Receipt installed)throws Exception {prepareLaunch(instance,installed,false);}
 private void prepareLaunch(ProsperoLibrary.Instance instance,ProsperoInstall.Receipt installed,boolean offline)throws Exception {
  if(offline&&(!ProsperoChannel.offline()||offlineAccount==null||!offlineAccount.valid(System.currentTimeMillis())))throw new java.io.IOException("Offline profile expired. Verify your account again on your computer.");
  if(ProsperoChannel.tempGameTest()&&!offline&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis())))throw new java.io.IOException("Sign in with an owning Microsoft account before playing the full game.");
  if(installed.javaMajor>Runtime.version().feature())throw new java.io.IOException("This instance requires Java "+installed.javaMajor+"; this app includes Java "+Runtime.version().feature());
  boolean java17=ProsperoVersions.java17(instance.version);
  if(!launchable(instance.version,instance.loader)||!java17&&!("SDL".equals(installed.window)||(ProsperoGraphics.glfw(instance.version)&&"GLFW".equals(installed.window)))){message="Coming soon for this version. Downloads are kept.";return;}

  if("fabric".equals(instance.loader)){var work=library.game(instance);ProsperoDependencies.prepareJavaCompatibility(modrinth.local(work,ProsperoModrinth.Kind.MOD).stream().filter(file->!file.disabled()).map(file->work.resolve("mods").resolve(file.filename())).toList(),work,instance.version);}
  if (!instance.mcvr()&&ProsperoControlifyGuidePreset.applies(instance.version, instance.loader)) {
   Path work = library.game(instance);
   if (modrinth.hasControlify(work)) {
    try { ProsperoControlifyGuidePreset.prepare(work); }
    catch (java.io.IOException failure) { System.err.println("Controlify screen guide preset could not be saved."); }
   }
  }
  neo=null;
  if("neoforge".equals(instance.loader)){
   neo=new ProsperoNeoForge(cacheRoot,instance.version);
   neo.requireModules();
  }
  microphone.prepare(); // Automatic system input; physical controller/system mute remains authoritative.
  installer.verify(installed);receipt=installed;if(java17)verifyJava17Runtime(Path.of("/app0"),ProsperoJava17.binding(installed));loader=java17?null:installer.loader(installed);if(neo!=null)loader=neo.loader(loader);if("fabric".equals(instance.loader)){var f=fabric.read(instance.version);if(java17)fabric.verify(f);else loader=fabric.loader(f,loader);fabricLoaderVersion=f.loader;}detail=instance;offlineLaunch=offline;localLaunchName=localProfileSelected()?library.settings().localPlayer:"";launchPrepared=true;launch=!awaitingTutorial;message="Starting "+instance.name;
 }
 static boolean supported(String version){return ProsperoVersions.java17(version)||"26.2".equals(version)||"26.3".equals(version)||ProsperoVersions.release264(version)||snapshot(version)||Prospero121.supported(version,"vanilla");}
 static boolean supported(String version,String loader){
  if("horizon".equals(loader))return ProsperoLibrary.horizon(version,loader);
  if(ProsperoVersions.release264(version))return "vanilla".equals(loader)||"fabric".equals(loader);
  if("neoforge".equals(loader))return ProsperoNeoForge.supports(version);
  if(ProsperoVersions.java17(version))return "vanilla".equals(loader)||("fabric".equals(loader)&&ProsperoFabric.java17Supported(version));
  return ProsperoVersions.release121(version)?Prospero121.supported(version,loader):supported(version);}
 static boolean experimental(String version,String loader){
  if("horizon".equals(loader))return ProsperoLibrary.horizon(version,loader);
  if(ProsperoVersions.release264(version))return "vanilla".equals(loader)||"fabric".equals(loader);
  if("neoforge".equals(loader))return ProsperoNeoForge.supports(version);
  if(ProsperoVersions.java17(version))return supported(version,loader)&&("fabric".equals(loader)||!"1.20.1".equals(version));
  return Prospero121.experimental(version,loader);
 }
 private static String java17Badge(String version){
  return (ProsperoVersions.release264(version)||ProsperoVersions.java17(version))&&experimental(version,"vanilla")?"  [Experimental]":"";
 }
 static void verifyJava17Runtime(Path app,String group)throws java.io.IOException{
  for(String name:List.of("java17-"+group+".bin","assets/java17/lib/modules",
      "assets/java17/classes/HelloLts.class","assets/java17/extra/lwjgl"+group+".jar")){
   Path path=app.resolve(name);
   if(!Files.isRegularFile(path)||!Files.isReadable(path)||Files.size(path)==0)
    throw new java.io.IOException("Java 17 file missing or unreadable: "+name+". Install the full MCVR folder.");
  }
 }
 static String java17Launch(String[] args)throws Exception{
  if(current.receipt==null||!ProsperoVersions.java17(current.receipt.version))return null;
  String version=current.receipt.version;
  if(!supported(version,current.detail.loader))throw new java.io.IOException("Unsupported Java 17 loader");
  List<String> libraries="fabric".equals(current.detail.loader)?current.fabric.java17Libraries(version):List.of();
  if(!libraries.isEmpty())ProsperoFabric.prepareJava17Cache(current.library.game(current.detail),version);
  return ProsperoJava17.prepare(Path.of("/download0/prospero-java17.launch"),current.cacheRoot,current.receipt,args,libraries);
 }
 static boolean developmentTest(String version,String loader){
  if(ProsperoVersions.java17(version))return false;
  return ProsperoGraphics.zink(version,loader)&&!Prospero121.supported(version,loader);}
 static boolean launchable(String version,String loader){return supported(version,loader)||developmentTest(version,loader);}
 private boolean draftJava17(){return !versions.isEmpty()&&ProsperoVersions.java17(versions.get(versionChoice).id());}
 private void selectVanilla17(){if(draftJava17()&&!supported(versions.get(versionChoice).id(),draftLoader==1?"fabric":"vanilla"))draftLoader=0;}
 private boolean draftSupported(String version){if(draftLoader==HORIZON)return ProsperoLibrary.HORIZON_VERSION.equals(version);if(draftLoader==3)return ProsperoNeoForge.supports(version);return ProsperoVersions.java17(version)&&draftLoader<FABRIC_MCVR?launchable(version,"vanilla"):draftLoader>=FABRIC_MCVR?ProsperoLibrary.VR_VERSION.equals(version):launchable(version,draftLoader==1?"fabric":"vanilla");}
 private List<String> loaderChoices(){
  if(!draftJava17())return List.of("Vanilla"+(versions.isEmpty()?"":java17Badge(versions.get(versionChoice).id())),fabricLabel(),"Fabric MCVR",!versions.isEmpty()&&ProsperoNeoForge.supports(versions.get(versionChoice).id())?"NeoForge  [Experimental]":"NeoForge  [26.3 / 1.21.1]","Horizon (Rust)  [26.4.1]");
  String soon="  [Coming soon]";
  return List.of(draftSupported(versions.get(versionChoice).id())?"Vanilla"+java17Badge(versions.get(versionChoice).id()):"Vanilla"+soon,
                 ProsperoFabric.java17Supported(versions.get(versionChoice).id())?"Fabric  [Experimental]":"Fabric"+soon,"Fabric MCVR"+soon,"NeoForge"+soon,"Horizon (Rust)  [26.4.1]");
 }
 private String fabricLabel(){return !versions.isEmpty()&&ProsperoVersions.release264(versions.get(versionChoice).id())?"Fabric  [Experimental]":"Fabric";}
 static boolean selectedZink(){return current.receipt!=null&&ProsperoGraphics.zink(current.receipt.version,current.detail.loader);}
 static boolean configureSelectedSodiumLwjglTest(){return current.receipt!=null&&ProsperoGraphics.configureSodiumLwjglTest(current.receipt.version,current.detail.loader);}
 static boolean selectedGlfw(){return current.receipt!=null&&ProsperoGraphics.glfw(current.receipt.version)&&"GLFW".equals(current.receipt.window);}
 static boolean snapshot(String version){return java.util.Set.of("26.4-snapshot-1","26.4-snapshot-2","26.4-snapshot-3","26.4-snapshot-4","26.4-snapshot-5","26.4-snapshot-6").contains(version==null?"":version);}
 static void verifyHorizon(Path app)throws java.io.IOException {
  for(String name:List.of("horizon.bin","horizon-facts.zip","horizon-wasm-std.wasm")){
   Path file=app.resolve(name);
   if(!Files.isRegularFile(file)||Files.size(file)==0)throw new java.io.IOException("Missing "+name+". Install the full MCVR folder.");
  }
 }
 private void play(){if(detail==null||busy)return;if(detail.horizon()){install(true);return;}if(!launchable(detail.version,detail.loader)){message="26.2".equals(detail.version)&&"fabric".equals(detail.loader)?"Fabric for Minecraft 26.2 is coming soon. Your downloads and worlds are kept.":ProsperoGraphics.release261(detail.version)?"26.1 Zink development testing is unavailable in this build. Downloads and worlds are kept.":"Coming soon for this version. Downloads and worlds are kept.";feedback("error");return;}if(ProsperoChannel.tempGameTest()&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis()))){page=3;tab=2;top=false;row=0;signIn();return;}awaitingTutorial=ProsperoChannel.tempGameTest()&&library.settings().showControls;if(awaitingTutorial){page=11;row=1;top=false;launchPrepared=false;}if(!detail.ready){install(true);return;}var instance=detail;runTask("VERIFY",attempt->{var installed=installer.ensure(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),false);ensureFabricCache(instance,attempt,false);synchronized(this){if(!cancelled(attempt)){task="VERIFY";completed=0;total=1;cached=null;}}installDefaultContent(instance,attempt);repairDependencies(instance,attempt,false);synchronized(this){if(!cancelled(attempt))prepareLaunch(instance,installed);}});}
 private void playOffline(){
  if(detail==null||busy)return;
  if(!ProsperoChannel.offline()){message="This is the Demo branch.";return;}
  offlineAccount=ProsperoOfflineAccount.load(library.root,System.currentTimeMillis());
  if(offlineAccount==null){message="A verified offline profile is required. Export it from your computer.";return;}
  if(!launchable(detail.version,detail.loader)||!detail.ready){message="Download a supported instance before playing offline.";return;}
  var instance=detail;runTask("VERIFY",attempt->{var installed=installer.ensure(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),true);ensureFabricCache(instance,attempt,true);synchronized(this){if(!cancelled(attempt)){task="VERIFY";completed=0;total=1;cached=null;}}repairDependencies(instance,attempt,true);synchronized(this){if(!cancelled(attempt))prepareLaunch(instance,installed,true);}});
 }
 static int keyboardMove(int selected,int direction){
  if(selected<0||selected>=45)throw new IllegalArgumentException("Invalid keyboard selection");
  int row=selected/10,col=selected%10;
  if(direction==1||direction==-1){int count=row==4?5:10;return row*10+Math.floorMod(col+direction,count);}
  if(direction==-10)return row==4?31+2*col:row==0?40+col/2:selected-10;
  if(direction==10)return row==3?40+col/2:row==4?1+2*col:selected+10;
  throw new IllegalArgumentException("Invalid keyboard direction");
 }
 private void beginName(int back){keyboardReturn=back;page=6;keyboard=back==12?(contentInstalled?installedQuery:contentQuery):back==5?detail.name:draftName;originalText=keyboard;key=0;}
 private int keyboardLimit(){
  return keyboardReturn==3?16:40;
 }
 private void keyboard(int buttons)throws Exception {
  if((buttons&0x80)!=0)key=keyboardMove(key,-1);if((buttons&0x20)!=0)key=keyboardMove(key,1);
  if((buttons&0x10)!=0)key=keyboardMove(key,-10);if((buttons&0x40)!=0)key=keyboardMove(key,10);
  if((buttons&0x4000)!=0&&key>=40){int[]actions={0x1000,0x200,0x100,0x2000,0x8000};buttons=(buttons&~0x4000)|actions[key-40];}

  final String chars=lowercase?"1234567890qwertyuiopasdfghjkl_zxcvbnm .-":"1234567890QWERTYUIOPASDFGHJKL_ZXCVBNM .-";
  if((buttons&0x100)!=0)lowercase=!lowercase;
  if((buttons&0x200)!=0&&keyboard.length()<keyboardLimit())keyboard+=" ";
  if((buttons&0x8)!=0)keyboard="";

  if((buttons&0x4000)!=0&&keyboard.length()<keyboardLimit())keyboard+=chars.charAt(key);
  if((buttons&0x1000)!=0&&!keyboard.isEmpty())keyboard=keyboard.substring(0,keyboard.length()-1);
  if((buttons&0x8000)!=0){if(keyboardReturn==3){library.localProfile(keyboard,true);message="Offline profile saved. You can download and play without Microsoft sign-in.";}else if(keyboardReturn==12){if(contentInstalled){installedQuery=keyboard.strip();filterInstalled(0);}else{contentQuery=keyboard.strip();contentTotal=0;contentOffset=0;contentHits=List.of();hitStart=0;browse();}}else if(keyboardReturn==19){
    if(worldPane==WorldPane.SAVES)worldTask(ProsperoWorlds.Action.RENAME,null);
    else{packQuery=keyboard.strip();openPacks(false,0);}
   }else if(keyboardReturn==5)library.rename(detail,keyboard);else{draftName=ProsperoLibrary.clean(keyboard);customName=true;}page=keyboardReturn;}
  if((buttons&0x2000)!=0){keyboard=originalText;page=keyboardReturn;}
 }
 private boolean webFromWorlds;
 private void openWeb()throws Exception {openWeb("");}
 private void openWeb(String focus)throws Exception {
  webFromWorlds=!focus.isEmpty();
  if(busy||webMutating)throw new java.io.IOException("Wait for the current operation before opening local management");
  stopWeb();page=15;webAddress=0;webError="Starting";
  try{final String selectedInstance=detail.id;web=new ProsperoWeb(library,new ProsperoWeb.Owner(){
   public String selectedInstance(){return selectedInstance;}
   public Object snapshot(){synchronized(ProsperoLauncher.this){return Map.of("worldFocus",focus,"worldInstance",selectedInstance,"instances",library.instances().stream().map(i->Map.of("id",i.id,"name",i.name,"version",i.version,"loader",i.loader,"profile",i.loaderLabel(),"icon",i.icon,"customIcon",!library.artwork(i).isEmpty())).toList(),"theme",ProsperoTheme.web(library.settings().theme));}}
   public void begin()throws Exception{synchronized(ProsperoLauncher.this){if(page!=15||busy||launch||webMutating)throw new ProsperoWeb.Refused(409,"Instance content is locked by the launcher or game");webMutating=true;cached=null;}}
   public void end(boolean changed){synchronized(ProsperoLauncher.this){webMutating=false;if(changed){localContent=List.of();message="Changes saved in the browser.";}cached=null;}}
  },Integer.getInteger("ps5.launcher.web.port",8092));}catch(java.io.IOException unavailable){webError="Unavailable: port binding failed. Close and reopen to retry.";}
  cached=null;
 }
 private void stopWeb(){if(web!=null){web.close();web=null;}cached=null;}
 synchronized String[] tick(int buttons){
  int desktopTag=buttons>>>28;
  boolean action=desktopTag==0?(buttons&0xf008)!=0:
      desktopTag!=1||(buttons&0x8000)!=0;
  if(action){
   // Foreground actions win. Scrolling and pointer hover can continue.
   migrationEpoch++;
   migrationAfter=System.nanoTime()+600_000_000L;
  }
  String[] before=state();int serial=feedbackSerial;String[] after=tickModel(buttons);
  if(buttons==0)queueMigration();
  if(buttons!=0&&serial==feedbackSerial){
   boolean changed=false;for(int at:new int[]{2,8,9,10,11,12,13,15,19,22,24,26,27,28,29,30,31,64,68,75,79})changed|=!before[at].equals(after[at]);
   if(changed)feedback((buttons&0x2000)!=0?"back":(buttons&0xf008)!=0?"confirm":"move");
  }
  return state();
 }
 private boolean migrationAllowed(long epoch){
  return !migrationClosed&&!busy&&!webMutating&&web==null&&!launch&&!launchPrepared&&epoch==migrationEpoch;
 }
 private void queueMigration(){
  if(inWorlds()||page==STORAGE_PAGE||library.legacy==null||migrationWorker!=null||migrationFinished||
      System.nanoTime()<migrationAfter||!migrationAllowed(migrationEpoch))return;
  var instances=library.instances();
  var chosen=detail!=null&&library.usesLegacy(detail)&&!migrationFailed.contains(detail.id)?detail:
      instances.stream().filter(i->library.usesLegacy(i)&&!migrationFailed.contains(i.id)).findFirst().orElse(null);
  boolean moveCache=chosen==null&&cacheRoot.equals(library.legacy.resolve("cache"))&&!migrationFailed.contains("cache");
  String unit=chosen!=null?chosen.id:moveCache?"cache":"cleanup";
  long epoch=migrationEpoch;
  migrationWorker=new Thread(()->moveLibraryUnit(chosen,moveCache,unit,epoch),"ProsperoCraft storage");
  migrationWorker.setDaemon(true);
  try{migrationWorker.start();}catch(OutOfMemoryError refused){migrationWorker=null;migrationFinished=true;}
 }
 private void moveLibraryUnit(ProsperoLibrary.Instance instance,boolean moveCache,String unit,long epoch){
  try{
   if(instance==null&&!moveCache){
    for(var entry:library.instances()){
     ProsperoMigration.recoverRetired(ProsperoLibrary.instanceDir(library.legacy,entry),
         ProsperoLibrary.instanceDir(library.root,entry));
    }
    ProsperoMigration.recoverRetired(library.legacy.resolve("cache"),library.root.resolve("cache"));
    ProsperoMigration.retireCatalog(library.legacy,library.root);
    synchronized(this){migrationFinished=true;}
    return;
   }
   Path source=moveCache?library.legacy.resolve("cache"):ProsperoLibrary.instanceDir(library.legacy,instance);
   Path target=moveCache?library.root.resolve("cache"):ProsperoLibrary.instanceDir(library.root,instance);
   Path staged=ProsperoMigration.stage(source,target,library.root.resolve(".prospero-staged"),
       (phase,done,total)->{
        synchronized(this){
         if(!migrationAllowed(epoch))return false;
         migratingId=unit;
         migrationStatus=total>0?phase+" · "+(int)(100.0*done/total)+"%":phase;
         cached=null;
         return true;
        }
       });
   Path retired;
   synchronized(this){
    if(!migrationAllowed(epoch))return;
    if(moveCache){
     ProsperoMigration.publish(staged,target);
     cacheRoot=target;
     installer=installSource==null?new ProsperoInstall(target):new ProsperoInstall(target,installSource);
     fabric=new ProsperoFabric(target);
    }else library.publishInstance(instance,staged);
    retired=ProsperoMigration.retire(source,target);
   }
   ProsperoMigration.finishRetirement(retired);
  }catch(java.io.IOException failure){
   synchronized(this){
    if(migrationAllowed(epoch)){
     migrationFailed.add(unit);
     if(unit.equals("cleanup"))migrationFinished=true;
     System.err.println("PS5_STORAGE unit="+(moveCache?"CACHE":instance==null?"CATALOG":"INSTANCE")+
         " migration=DEFERRED code="+ProsperoStorage.code(failure));
    }
   }
  }finally{
   synchronized(this){
    migratingId="";migrationStatus="";migrationWorker=null;
    migrationAfter=System.nanoTime()+600_000_000L;
    cached=null;
   }
  }
 }
 private int tabPage(){return switch(tab){case 0->0;case 1->2;default->3;};}
 private void moveTab(int direction){selectTab(Math.floorMod(tab+direction,3));}
 private static String qrMatrix(String address){
  var qr=ProsperoQrCode.encodeText(address,ProsperoQrCode.Ecc.MEDIUM);
  int size=qr.size+8;
  StringBuilder matrix=new StringBuilder(size*size+4).append(size).append(':');
  for(int y=-4;y<qr.size+4;y++)for(int x=-4;x<qr.size+4;x++)matrix.append(qr.getModule(x,y)?'1':'0');
  return matrix.toString();
 }
 private static final class Welcome {
  static final String invite="https://discord.gg/3QaDcshhmY";
  static final String qr=qrMatrix(invite);
 }
 private void selectTab(int next){
  if(page==12){rememberMods();stopThumbnails();if("MODRINTH".equals(task)||"MODPACK".equals(task))cancel();}
  int keep=(page==4||page==5)&&detail!=null?library.instances().indexOf(detail):0;
  tab=next;page=tabPage();
  if(page==2){settingsFirst=0;refreshLossless();}
  top=false;selected=tab==0?Math.max(0,keep):0;row=0;cached=null;
 }
 private void createInstance(){page=1;tab=0;top=false;row=0;if(versions.isEmpty()&&!busy)catalog();}
 private int cardCount(){return library.instances().size()+1;}
 private void navigateCards(int buttons){
  int first=selected/8*8,slot=selected-first,count=cardCount();
  if((buttons&0x80)!=0)selected=Math.max(0,selected-1);
  if((buttons&0x20)!=0)selected=Math.min(count-1,selected+1);
  if((buttons&0x10)!=0){if(slot<4)top=true;else selected-=4;}
  if((buttons&0x40)!=0&&slot<4)selected=Math.min(count-1,first+4+slot);
 }
 private void cardPage(int direction){int next=selected/8*8+direction*8;if(next>=0&&next<cardCount()){selected=Math.min(cardCount()-1,next+selected%8);top=false;}}
 private int listFirst=0,listReturnFirst=0;
 private int visibleListFirst(int size){int visible=page==13?7:8;listFirst=Math.max(0,Math.min(Math.min(listFirst,row),Math.max(0,size-visible)));if(row>=listFirst+visible)listFirst=row-visible+1;return listFirst;}
 private List<String> choices(){return switch(dropdownKind){
  case MOD_REQUIREMENTS->requirements;
  case WORLD_RESTORE->worlds.get(worldSelected).backups().stream().map(p->ProsperoWorlds.stamp(p)+"    "+worlds.get(worldSelected).name()).toList();
  case HOME_TILE->!ProsperoTile.CREATION_ENABLED?List.of("Back","Delete shortcut…","Disable direct launch"):List.of("Back","Save standalone app with "+onlineSeats.size()+" online guest(s)","Test saved launch","Browser / export","Disable direct launch","Recreate standalone app with a new title ID","Delete shortcut…");
  case TILE_LIST->java.util.stream.Stream.concat(java.util.stream.Stream.of("Back"),tileIds.stream()).toList();
  case TILE_DELETE->List.of("Cancel","Delete "+deleteTitle+" only (keep worlds)");
  case TILE_COPY->List.of("Cancel","Copy library and accounts to shared storage on restart","Original stays as backup. Requires space for a full copy.");
  case HORIZON_CONTENT->rustContent.labels();
  case SHARING->shareOptions();
  case MOD_DETAILS->modLabels;
  case MOD_VERSION_PICKER->releaseLabels;
  case GUEST_PICKER->guestChoices.stream().map(ProsperoGuestAccounts.Action::label).toList();
  case GUEST_REMOVE->List.of("Cancel","Unlink from this console");
  case 0->versions.stream().map(v->v.id()+(v.type().equals("snapshot")?"  [snapshot]":"")+(draftSupported(v.id())?java17Badge(v.id()):"  [Coming soon]")).toList();case 1,2->List.of(ProsperoLibrary.ICONS);case 3->java.util.stream.IntStream.range(0,ProsperoLibrary.RESOLUTIONS.length).mapToObj(ProsperoLibrary::resolutionLabel).toList();case MEMORY_PICKER->ProsperoHeap.LABELS;case 4->List.of("1","2","3","4","5","6");case 6->loaderChoices();case KEYBOARD_PICKER->ProsperoInput.KEYBOARD;case 7->ProsperoInput.LABELS;case 8->List.of(THEMES);case 9->List.of("Quick refresh - launch cache","Full repair - verify every file");default->List.of(BACKGROUNDS);};}
 private void dropdown(int kind,int choice){dropdownKind=kind;dropdownChoice=choice;dropdownReturn=page;dropdownRow=row;listReturnFirst=listFirst;page=10;row=choice;listFirst=Math.max(0,choice-7);top=false;}
 private void pickVersion(String project,String title){
  if(module(project)!=0){message="Bundled with this MCVR release.";return;}
  if(project.isBlank()){message="Manual mod. Find its project in Browse.";return;}
  stopThumbnails();
  var instance=detail;
  message="Loading Fabric versions for "+instance.version;
  runTask("MODRINTH",attempt->{
   var options=modrinth.forLoader(instance.loader).releases(project,instance.version,instance.loader,()->cancelled(attempt));
   var game=library.game(instance);
   var installed=modrinth.installed(game).files.stream().filter(f->f.project().equals(project)&&f.kind()==ProsperoModrinth.Kind.MOD)
     .map(ProsperoModrinth.File::version).findFirst().orElse("");
   synchronized(this){
    if(cancelled(attempt)||page!=12||detail!=instance)return;
    if(options.isEmpty()){message="No downloadable Fabric versions for "+instance.version;return;}
    versionProject=project;versionTitle=title;releases=options;
    var queued=contentQueue.stream().filter(q->q.project().equals(project)&&q.kind()==contentKind).findFirst();
    var labels=new ArrayList<String>();
    labels.add("Automatic (resolve dependencies)");
    int selected=0;
    for(var option:options){
     boolean pending=queued.isPresent()&&option.id().equals(queued.get().version());
     if(pending)selected=labels.size();
     labels.add((pending?"Queued  ":option.id().equals(installed)?"Installed  ":"")+option.display());
    }
    if(queued.isPresent())labels.add("Remove from queue");
    releaseLabels=List.copyOf(labels);
    message="Choose a version to queue. Download checks dependencies and backs up replacements.";
    dropdown(MOD_VERSION_PICKER,selected);
   }
  });
 }
 private void choose()throws Exception {
  if(dropdownKind==MOD_REQUIREMENTS){page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;message="";return;}
  if(dropdownKind==WORLD_RESTORE){
   Path backup=worlds.get(worldSelected).backups().get(row);
   page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;
   worldTask(ProsperoWorlds.Action.RESTORE,backup);return;
  }
  if(dropdownKind==TILE_LIST||dropdownKind==TILE_DELETE||dropdownKind==TILE_COPY){
   int selected=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;
   if(selected==0)return;
   if(dropdownKind==TILE_LIST){deleteTitle=tileIds.get(selected-1);dropdown(TILE_DELETE,0);return;}
   if(dropdownKind==TILE_COPY){
    if(selected!=1)return;
    if(!ProsperoStorageRoot.marker(ProsperoTile.COPY,"share-v1"))Files.writeString(ProsperoTile.COPY,"share-v1",StandardOpenOption.CREATE_NEW);
    tileNotice="Restart MCVR to copy. Then save the standalone app again.";return;
   }
   try{
    ProsperoTile.remove(ProsperoTile.APP,ProsperoTile.HOME,detail.id,deleteTitle);
    tileNotice="Removed "+deleteTitle+". Close MCVR to refresh Home. Worlds kept.";
   }catch(java.io.IOException denied){tileNotice="Cannot remove "+deleteTitle+". Check for extra files or a mounted app.";}
   return;
  }
  if(dropdownKind==HOME_TILE){int selected=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;homeChoice(ProsperoTile.CREATION_ENABLED||selected==0?selected:selected==1?6:4);return;}
  if(dropdownKind==HORIZON_CONTENT){
   int count=rustContent.entries.size();
   if(row==0||row==count+1){
    openHorizon(row==0&&rustContent.downloads?rustContent.category:"sync","",rustContent.category);
   }else if(row==count+2){
    rustContent.clear();row=0;listFirst=0;message="Queued changes cleared.";
   }else if(rustContent.quick()){
    String id=rustContent.entries.get(row-1).key().substring(rustContent.category.length()+1);
    openHorizon(rustContent.category.equals("worlds")?"world":"server",id,"");
   }else{rustContent.toggle(row-1);message="* Applies on Play or Apply.";}
   cached=null;return;
  }
  if(dropdownKind==SHARING){int selected=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;chooseSharing(selected);return;}
  if(dropdownKind==MOD_DETAILS){chooseModAction();return;}
  if(dropdownKind==MOD_VERSION_PICKER){
   Path game=library.game(detail);
   var item=new ProsperoModrinth.Selection(versionProject,versionTitle,contentKind);
   if(row>releases.size()){
    modrinth.toggle(game,item);message="Removed from queue";
   }else{
    if(row>0){
     var release=releases.get(row-1);
     item=new ProsperoModrinth.Selection(versionProject,versionTitle,contentKind,release.id(),release.number());
    }
    modrinth.select(game,item);
    message="Queued "+versionTitle+" "+(row==0?"(automatic)":item.label())+". Use Download in Browse.";
   }
   contentQueue=modrinth.queue(game);page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;return;
  }
  if(dropdownKind==GUEST_PICKER||dropdownKind==GUEST_REMOVE){guestChoice();return;}
  if(dropdownKind==9){int choice=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;if(choice==0)refreshCache();else install(false);return;}switch(dropdownKind){case MEMORY_PICKER->heap.save(row);case 0->{if(draftLoader>=FABRIC_MCVR&&!draftSupported(versions.get(row).id()))throw new java.io.IOException(draftLoader==3?"NeoForge requires 26.3 or 1.21.1":draftLoaderLabel()+" requires "+(draftLoader==HORIZON?ProsperoLibrary.HORIZON_VERSION:ProsperoLibrary.VR_VERSION));versionChoice=row;selectVanilla17();if(!customName)draftName=defaultName(versions.get(row).id());}case 1->draftIcon=row;case 2->library.icon(detail,row);case 3->{library.settings().resolution=row;library.save();}case 4->{library.settings().workers=row+1;library.save();}case 5->{library.settings().background=row+1;library.save();}case 8->{int before=library.settings().theme;library.settings().theme=row;try{library.save();}catch(Exception failed){library.settings().theme=before;throw failed;}}case 7,KEYBOARD_PICKER->{
  int index=dropdownKind==KEYBOARD_PICKER?0:bindingIndex;
  int[] keys=index<5?library.settings().inputExtras:library.settings().controllerKeys;
  int before=keys[index];keys[index]=dropdownKind==KEYBOARD_PICKER?row:ProsperoInput.CODES.get(row);
  try{library.save();}catch(Exception failed){keys[index]=before;throw failed;}
 }case 6->{selectLoader(row);if(!customName&&!versions.isEmpty())draftName=defaultName(versions.get(versionChoice).id());}}page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;}
 private boolean canUseMods(){return detail!=null&&(detail.horizon()||Set.of("fabric","neoforge").contains(detail.loader));}
 private void openContent(ProsperoModrinth.Kind kind)throws Exception {
  if(kind==ProsperoModrinth.Kind.MOD&&!canUseMods())return;
  packBrowse=false;confirmPack="";approvedView=confirmPreset=false;contentKind=kind;shadowScale=kind==ProsperoModrinth.Kind.SHADER?ProsperoShaderSettings.scale(library.game(detail)):100;installedQuery="";installedFilter=0;installedStart=browseStart=0;contentInstalled=false;activeContentIcon="";contentQuery="";contentOffset=0;contentTotal=0;hitStart=0;contentHits=List.of();contentQueue=modrinth.queue(library.game(detail));
  if(kind==ProsperoModrinth.Kind.MOD){openModTab(memory().tab);return;}
  page=12;row=0;top=false;browse();}
 private int hitStart;
 private Thread thumbnails;
 private void stopThumbnails(){
  if(thumbnails!=null){thumbnails.interrupt();thumbnails=null;}
 }
 private void loadThumbnails(Path game,List<ProsperoModrinth.Hit> hits,int visible){
  stopThumbnails();
  thumbnails=new Thread(()->{
   Thread self=Thread.currentThread();
   for(int n=0;n<hits.size();n++){
    var hit=hits.get((visible+n)%hits.size());
    synchronized(this){
     if(self!=thumbnails||page!=12||contentInstalled)return;
     if(contentIcons.containsKey(hit.id())||hit.icon().isEmpty())continue;
    }
    String icon=modrinth.icon(game,hit.id(),hit.icon(),self::isInterrupted);
    synchronized(this){
     if(self!=thumbnails||page!=12||contentInstalled)return;
     if(!icon.isEmpty()){contentIcons.put(hit.id(),icon);cached=null;}
    }
   }
  },"ProsperoCraft search icons");
  thumbnails.setDaemon(true);thumbnails.start();
 }
 private void browse(){browse(contentOffset,row);}
 private void browse(int offset,int focus){
  if(busy)return;
  stopThumbnails();
  var instance=detail;var kind=contentKind;String query=contentQuery;boolean installedView=contentInstalled,approved=approvedView,packs=packBrowse;
  int start=approved?0:Math.max(0,offset-8);
  message=installedView?"Reading installed files":approved?"Reading approved mods":"Loading Modrinth";
  runTask("MODRINTH",attempt->{
   Path game=library.game(instance);
   var locals=displayMods(instance,kind);
   var result=installedView?null:approved?choicesForMods(query,instance):modrinth.forLoader(instance.loader).search(kind,instance.version,instance.loader,query,start,()->cancelled(attempt),packs);
   var icons=new HashMap<String,String>();
   if(installedView)for(var local:locals){
    if(cancelled(attempt))return;
    if(module(local.project())==0&&!local.project().isEmpty()&&!icons.containsKey(local.project()))
     icons.put(local.project(),modrinth.cachedIcon(game,local.project()));
   }
   synchronized(this){
    if(cancelled(attempt)||detail!=instance||page!=12)return;
    localContent=locals;row=focus;cached=null;
    if(installedView){
     allInstalled=locals;filterInstalled(offset);contentIcons.putAll(icons);message="";return;
    }
    hitStart=start;contentHits=result.hits();
    int end=start+contentHits.size();
    contentTotal=contentHits.size()<ProsperoModrinth.SEARCH_LIMIT?end:Math.max(end,result.total());
    if(contentHits.isEmpty()){contentTotal=0;hitStart=0;}
    contentOffset=Math.max(hitStart,Math.min(offset,lastOffset()));
    if(row>=4&&row<4+capacity()&&row>=4+contentRows())row=contentRows()==0?0:3+contentRows();
    if(contentIcons.size()>96)contentIcons.clear();
    message=contentHits.isEmpty()?"No compatible results. Try another search.":"";
    if(!contentHits.isEmpty())loadThumbnails(game,contentHits,contentOffset-start);
   }
  });
 }
 private int lastOffset(){return Math.max(0,(contentTotal+columns()-1)/columns()*columns()-capacity());}
 private ProsperoModrinth.Hit visibleHit(int slot){return contentHits.get(contentOffset-hitStart+slot);}
 private void moveSearch(int index){moveSearch(index,false);}
 private void moveSearch(int index,boolean jump){
  index=Math.max(0,Math.min(index,contentTotal-1));
  int offset=contentOffset;
  if(jump&&index>=offset+capacity())offset=Math.min(lastOffset(),offset+capacity());
  if(jump&&index<offset)offset=Math.max(0,offset-capacity());
  if(index<offset)offset=index/columns()*columns();
  if(index>=offset+capacity())offset=index/columns()*columns()+columns()-capacity();
  int focus=4+index-offset;
  if(offset<hitStart||Math.min(contentTotal,offset+capacity())>hitStart+contentHits.size()){
   browse(offset,focus);return;
  }
  contentOffset=offset;row=focus;
 }
 private static final int SHADOW_BUTTON=16,INSTALLED_BUTTON=17;
 private boolean hasApproved(){
  return contentKind==ProsperoModrinth.Kind.MOD&&detail!=null&&"fabric".equals(detail.loader)&&ProsperoLibrary.VR_VERSION.equals(detail.version);
 }
 private static final int BROWSE_TAB=38,APPROVED_TAB=36,INSTALLED_TAB=37,PRESET=39,MOD_DETAILS=18,MOD_REQUIREMENTS=19;
 private static final int PACK_TAB=40;
 private boolean packBrowse;
 private String confirmPack="";
 private static final List<Integer> MOD_TABS=List.of(BROWSE_TAB,APPROVED_TAB,INSTALLED_TAB,PACK_TAB);
 private record ModPosition(String query,int offset,int slot,String project){}
 private static final class ModMemory {
  int tab=BROWSE_TAB,filter;
  final Map<Integer,ModPosition> positions=new HashMap<>();
 }
 private final Map<String,ModMemory> modMemory=new HashMap<>();
 private ModMemory memory(){return modMemory.computeIfAbsent(detail.id,k->new ModMemory());}
 private int activeModTab(){return packBrowse?PACK_TAB:contentInstalled?INSTALLED_TAB:approvedView?APPROVED_TAB:BROWSE_TAB;}
 private boolean offersPreset(){return !packBrowse&&hasApproved()&&(detail.psvr2||detail.couch);}
 private String modKey(int slot){
  if(!contentInstalled)return visibleHit(slot).id();
  var file=localContent.get(contentOffset+slot);
  return file.project().isEmpty()?file.filename():file.project();
 }
 private int rememberedSlot(){
  var pos=memory().positions.get(activeModTab());
  if(pos==null)return 0;
  for(int i=0;i<contentRows();i++)if(modKey(i).equals(pos.project()))return i;
  return Math.max(0,Math.min(contentRows()-1,pos.slot()));
 }
 private void rememberMods(){
  if(page!=12||contentKind!=ProsperoModrinth.Kind.MOD||detail==null)return;
  var mem=memory();mem.tab=activeModTab();mem.filter=installedFilter;
  int slot=row>=4&&row<4+contentRows()?row-4:rememberedSlot();
  mem.positions.put(mem.tab,new ModPosition(contentInstalled?installedQuery:contentQuery,contentOffset,slot,
    slot<contentRows()?modKey(slot):""));
 }
 private void openModTab(int tab){
  if(tab==PACK_TAB&&"neoforge".equals(detail.loader)){message="Modpacks currently require Fabric.";return;}
  if(tab==APPROVED_TAB&&!hasApproved()){message="Approved mods are available for Fabric 26.3.";return;}
  rememberMods();stopThumbnails();
  var mem=memory();mem.tab=tab;
  var pos=mem.positions.getOrDefault(tab,new ModPosition("",0,0,""));
  packBrowse=tab==PACK_TAB;confirmPack="";approvedView=tab==APPROVED_TAB;contentInstalled=tab==INSTALLED_TAB;confirmPreset=false;
  installedFilter=mem.filter;
  if(contentInstalled)installedQuery=pos.query();else contentQuery=pos.query();
  cached=null;row=tab;contentOffset=pos.offset()/columns()*columns();hitStart=contentTotal=0;
  allInstalled=localContent=List.of();contentHits=List.of();page=12;top=false;
  browse();
 }
 private String claimUrl="";
 private int sharingRow(){return ProsperoChannel.tempGameTest()?3:1;}
 private List<ProsperoLibrary.Instance> previousLinks=List.of();
 private String discordHostId(){
  return session!=null&&!localProfileSelected()&&session.valid(System.currentTimeMillis())?session.id:"";
 }
 private List<String> shareOptions(){
  if(library.linked())return List.of("Cancel",library.settings().publicLan?"Stop public sharing for all instances":"Make Open to LAN public for all Fabric 26.3 worlds",
   library.announces(discordHostId())?"Send to Discord  /  Currently Active":"Send to Discord  /  Currently Off","Unlink playit.gg");
  var options=new ArrayList<>(List.of("Cancel","Link playit.gg account on your phone"));
  for(var old:previousLinks)options.add("Use link from "+old.name);
  return options;
 }
 private static com.google.gson.JsonElement claimPost(String endpoint,Map<String,String> values)throws Exception{
  var connection=(javax.net.ssl.HttpsURLConnection)java.net.URI.create("https://api.playit.gg/claim/"+endpoint).toURL().openConnection();
  try{
   connection.setInstanceFollowRedirects(false);connection.setUseCaches(false);
   connection.setConnectTimeout(8000);connection.setReadTimeout(10000);connection.setRequestMethod("POST");
   connection.setRequestProperty("Content-Type","application/json");
   connection.setDoOutput(true);
   try(var out=connection.getOutputStream()){out.write(new com.google.gson.Gson().toJson(values).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
   if(connection.getResponseCode()!=200)throw new java.io.IOException();
   try(var in=connection.getInputStream()){
    var json=com.google.gson.JsonParser.parseString(new String(in.readNBytes(16384),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    if(!"success".equals(json.get("status").getAsString()))throw new java.io.IOException();
    return json.get("data");
   }
  }finally{connection.disconnect();}
 }
 private void chooseSharing(int action)throws Exception{
  if(action==0||busy)return;
  Path path=library.shareKey();
  if(library.linked()){
   if(action==2){
    String id=discordHostId();
    if(id.isEmpty()){message="Sign in with Microsoft to announce your public worlds.";return;}
    boolean enable=!library.announces(id);
    library.announce(enable?id:"");
    message=enable?"MCVR Discord will show your Minecraft name, world, address and player limit when hosting publicly.":"Discord announcements off.";
    return;
   }
   if(action==3){library.announce("");library.shareLan(false);Files.deleteIfExists(path);message="Unlinked locally. Manage the agent on playit.gg.";return;}
   library.shareLan(!library.settings().publicLan);
   message=library.settings().publicLan?"Open to LAN is public for all Fabric 26.3 instances.":"LAN stays local for all instances.";return;
  }
  if(action>=2){library.importLink(previousLinks.get(action-2));message="Linked. Enable public sharing when ready.";return;}
  library.shareLan(false);
  claimUrl="";message="Connecting to playit.gg...";
  runTask("PLAYIT",attempt->{
   String alphabet="0123456789abcdefghjkmnpqrstvwxyz";
   var random=new java.security.SecureRandom();StringBuilder token=new StringBuilder();
   for(int i=0;i<6;i++)token.append(alphabet.charAt(random.nextInt(alphabet.length())));
   String code=token.toString();
   try{
    for(int n=0;n<100&&!cancelled(attempt);n++){
     String state=claimPost("setup",Map.of("code",code,"agent_type","self-managed","version","MCVR PS5")).getAsString();
     if(cancelled(attempt))return;
     if("UserAccepted".equals(state)){
      String key=claimPost("exchange",Map.of("code",code)).getAsJsonObject().get("secret_key").getAsString();
      if(key.isBlank()||key.length()>4096||key.chars().anyMatch(v->v<33||v>126))throw new java.io.IOException();
      synchronized(this){
       if(cancelled(attempt)||page!=3)return;
       var permissions=java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
       try(var out=Files.newByteChannel(path,Set.of(StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE),permissions)){
        var bytes=java.nio.charset.StandardCharsets.UTF_8.encode(key);
        while(bytes.hasRemaining())out.write(bytes);
       }
       message="Linked. Select playit.gg again to enable public LAN sharing.";
      }
      return;
     }
     if(!state.startsWith("WaitingForUser"))throw new java.io.IOException();
     synchronized(this){if(cancelled(attempt))return;claimUrl="https://playit.gg/claim/"+code;message="Waiting for playit.gg approval";cached=null;}
     Thread.sleep(2500);
    }
    throw new java.io.IOException();
   }catch(Exception e){synchronized(this){if(!cancelled(attempt))message="Link failed or expired. Try Triangle again.";}}
   finally{synchronized(this){if(!cancelled(attempt)){claimUrl="";cached=null;}}}
  });
 }
 private static int module(String id){return switch(id){case "@couch"->1;case "@vr"->2;case "@organize"->4;default->0;};}
 private List<ProsperoModrinth.Local> displayMods(ProsperoLibrary.Instance i,ProsperoModrinth.Kind kind)throws Exception{
  var list=new ArrayList<>(modrinth.local(library.game(i),kind));
  if(kind==ProsperoModrinth.Kind.MOD&&i.mcvr()){
   if((i.removed&1)==0)list.add(new ProsperoModrinth.Local("Couchcraft / MCVR","couchcraft-mcvr.jar","@couch",kind,!i.couch));
   if((i.removed&2)==0)list.add(new ProsperoModrinth.Local("Vivecraft / PS VR2","vivecraft-psvr2.jar","@vr",kind,(i.mode()&2)==0));
   if(i.hasOrganizer()&&i.organizer!=2)list.add(new ProsperoModrinth.Local("Organiz Inventory","organiz-inventory.jar","@organize",kind,i.organizer==1));
  }
  return List.copyOf(list);
 }
 private ProsperoModrinth.Results choicesForMods(String query,ProsperoLibrary.Instance i){
  var hits=new ArrayList<>(ProsperoModrinth.approved(query,i.couch).hits());
  if(i.hasOrganizer()&&"organiz inventory".contains(query.toLowerCase(Locale.ROOT)))
   hits.add(new ProsperoModrinth.Hit("@organize","Organiz Inventory","Merge stacks and sort the hotbar from your inventory",0));
  if(i.mcvr())for(var h:List.of(new ProsperoModrinth.Hit("@couch","Couchcraft / MCVR","Local split screen and minigames",0),
    new ProsperoModrinth.Hit("@vr","Vivecraft / PS VR2","PS VR2 and Sense controls",0))){
   if(h.title().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))hits.add(h);
  }
  return new ProsperoModrinth.Results(hits,hits.size());
 }
 private boolean removeMod(ProsperoLibrary.Instance i,ProsperoModrinth.Local item)throws Exception{
  int bit=module(item.project());
  if(bit==0)return modrinth.uninstall(library.game(i),item);
  if(bit==4){library.organizer(i,2);return true;}
  library.modules(i,i.mode()&~bit,i.removed|bit);return true;
 }
 private enum ModAction {RESTORE,QUEUE,VERSION,TOGGLE,UNINSTALL,REQUIREMENTS,BACK}
 private List<String> modLabels=List.of();
 private final List<ModAction> modActions=new ArrayList<>();
 private String modName="",modProject="",modHeading="";
 private ProsperoModrinth.Local modFile;
 private void modDetails(int slot){
  rememberMods();
  stopThumbnails();
  modFile=contentInstalled?localContent.get(contentOffset+slot):null;
  modName=contentInstalled?modFile.title():visibleHit(slot).title();
  modProject=contentInstalled?modFile.project():visibleHit(slot).id();
  if(!contentInstalled)modFile=localContent.stream().filter(i->i.project().equals(modProject)).findFirst().orElse(null);
  var queued=contentQueue.stream().filter(q->q.kind()==contentKind&&q.project().equals(modProject)).findFirst();
  var labels=new ArrayList<String>();modActions.clear();
  boolean approved=hasApproved()&&choicesForMods("",detail).hits().stream().anyMatch(h->h.id().equals(modProject));
  modHeading=modName+(approved?("  ·  Approved"):"");
  if(module(modProject)!=0){
   if(modFile==null){modActions.add(ModAction.RESTORE);labels.add("Restore and enable");}
   else{modActions.add(ModAction.TOGGLE);labels.add(modFile.disabled()?"Enable for this instance":"Disable for this instance");}
   modActions.add(ModAction.BACK);labels.add("Back to mods");
   if(modFile!=null){modActions.add(ModAction.UNINSTALL);labels.add("Uninstall from instance…");}
   modLabels=List.copyOf(labels);message="Bundled with MCVR. Restore in Approved. Other instances keep their settings.";
   dropdown(MOD_DETAILS,0);return;
  }
  if(modFile==null||queued.isPresent()){
   modActions.add(ModAction.QUEUE);labels.add(queued.isPresent()?"Remove from queue "+queued.get().label():"Add to queue");
  }
  if(modFile!=null){modActions.add(ModAction.TOGGLE);labels.add(modFile.disabled()?"Enable mod":"Disable mod");}
  if(!modProject.isEmpty()){modActions.add(ModAction.VERSION);labels.add("Choose version");}
  if(modFile!=null&&!"neoforge".equals(detail.loader)){modActions.add(ModAction.REQUIREMENTS);labels.add("Installed version and requirements");}
  modActions.add(ModAction.BACK);labels.add("Back to mods");
  if(modFile!=null){modActions.add(ModAction.UNINSTALL);labels.add("Uninstall…");}
  modLabels=List.copyOf(labels);
  message=modFile==null?"Download all checks required dependencies.":(modFile.disabled()?"Disabled · ":"Installed · ")+modFile.filename();
  dropdown(MOD_DETAILS,0);
 }
 private List<String> requirements=List.of();
 private String requirementsTitle="";
 private void installedRequirements(){
  var item=modFile;var instance=detail;
  message="Reading Fabric requirements";
  runTask("MOD",attempt->{
   var file=library.game(instance).resolve("mods").resolve(item.filename()+(item.disabled()?".disabled":""));
   var info=ProsperoDependencies.rootModule(file);
   var lines=new ArrayList<String>();
   info.depends().forEach((id,versions)->lines.add(id+"   "+String.join(" or ",versions)));
   if(lines.isEmpty())lines.add("No dependencies declared");
   synchronized(this){
    if(cancelled(attempt)||page!=12||detail!=instance)return;
    requirementsTitle=info.id()+"   "+info.version();requirements=List.copyOf(lines);
    message="Required versions from the installed Fabric manifest.";
    dropdown(MOD_REQUIREMENTS,0);
   }
  });
 }
 private void chooseModAction()throws Exception{
  var action=modActions.get(row);
  page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;message="";
  switch(action){
   case RESTORE->{
    int bit=module(modProject);
    if(bit==4)library.organizer(detail,0);
    else library.modules(detail,detail.mode()|bit,detail.removed&~bit);
    localContent=displayMods(detail,contentKind);message="Restored. Mode is now "+detail.modeLabel();
   }
   case QUEUE->{
    Path game=library.game(detail);
    modrinth.toggle(game,new ProsperoModrinth.Selection(modProject,modName,contentKind));
    contentQueue=modrinth.queue(game);
    message=contentQueue.stream().anyMatch(q->q.project().equals(modProject)&&q.kind()==contentKind)?"Queued. Choose Download all to install.":"Removed from queue.";
   }
   case VERSION->pickVersion(modProject,modName);
   case REQUIREMENTS->installedRequirements();
   case UNINSTALL->{pendingUninstall=modFile;uninstallReturnRow=row;page=14;row=0;}
   case TOGGLE->{
    var instance=detail;var item=modFile;int index=contentOffset+row-4;
    runTask("MOD",attempt->{
     ProsperoInstall.active(()->cancelled(attempt));int bit=module(item.project());
     if(bit==0)modrinth.toggleEnabled(library.game(instance),item);
     else if(bit==4)library.organizer(instance,instance.organizer==1?0:1);
     else library.modules(instance,instance.mode()^bit,instance.removed);
     var locals=displayMods(instance,contentKind);
     synchronized(this){if(!cancelled(attempt)){
      if(contentInstalled)afterInstalledChange(locals,index);else localContent=locals;
      message=item.disabled()?"Mod enabled.":"Mod disabled.";feedback("success");cached=null;
     }}
    });
   }
   case BACK->{}
  }
 }
 private void importPack(ProsperoModrinth.Hit hit){
  if(!hit.id().equals(confirmPack)){
   confirmPack=hit.id();message="Trust "+hit.title()+"? Press X again to create a new instance.";return;
  }
  confirmPack="";stopThumbnails();rememberMods();
  var instance=detail;
  message="Downloading "+hit.title();completed=0;total=1;
  runTask("MODPACK",attempt->{
   java.util.function.BooleanSupplier cancel=()->cancelled(attempt);
   var version=modrinth.version(hit.id(),"",ProsperoModrinth.Kind.MOD,instance.version,cancel);
   var pin=ProsperoModpack.archive(version);
   Path tmp=Files.createTempFile(library.root,"pack-",".mrpack");
   try{
    modrinth.download.obtain(pin,tmp,cancel);
    var copy=library.importPack(instance,tmp,modrinth.download,(text,done,size)->{
     synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}
    },cancel);
    synchronized(this){if(!cancelled(attempt)){
     detail=copy;selected=library.instances().indexOf(copy);page=4;row=0;top=false;message="Created "+copy.name;feedback("success");cached=null;
    }}
   }finally{Files.deleteIfExists(tmp);}
  });
 }
 private void modInput(int b)throws Exception{
  if((b&0x300)!=0){
   if(contentInstalled){installedInput(b);return;}
   int index=contentOffset+(row>=4&&row<4+capacity()?row-4:0)+((b&0x200)!=0?capacity():-capacity());
   if(contentTotal>0)moveSearch(index,true);
   return;
  }
  if(MOD_TABS.contains(row)){
   int index=MOD_TABS.indexOf(row);
   if((b&0x80)!=0)row=MOD_TABS.get(Math.max(0,index-1));
   else if((b&0x20)!=0)row=MOD_TABS.get(Math.min(MOD_TABS.size()-1,index+1));
   else if((b&0x40)!=0)row=0;
   else if((b&0x4000)!=0)openModTab(row);
   return;
  }
  if(row<4||row==PRESET){
   var tools=new ArrayList<>(List.of(0,1,3));
   if(contentInstalled)tools.add(2);
   if(offersPreset())tools.add(PRESET);
   int index=tools.indexOf(row);
   if(index<0){row=0;return;}
   if((b&0x10)!=0)row=activeModTab();
   else if((b&0x40)!=0&&contentRows()>0)row=4+rememberedSlot();
   else if((b&0x80)!=0)row=tools.get(Math.max(0,index-1));
   else if((b&0x20)!=0)row=tools.get(Math.min(tools.size()-1,index+1));
   else if((b&0x4000)!=0)switch(row){
    case 0->{stopThumbnails();beginName(12);}
    case 1->{if(packBrowse)message="Select a modpack below to create a separate instance.";else if(contentQueue.isEmpty())message="Choose a mod to add to the queue.";else downloadQueue();}
    case 2->{installedFilter=(installedFilter+1)%3;filterInstalled(0);}
    case 3->{
     if(contentInstalled){
      if(installedIcons){installedIcons=false;installedGrid=false;}
      else if(installedGrid)installedIcons=true;
      else installedGrid=true;
      filterInstalled(contentOffset);
     }
     else{
      installedGrid=!installedGrid;
      int offset=Math.min(lastOffset(),contentOffset/columns()*columns());
      if(offset<hitStart||Math.min(contentTotal,offset+capacity())>hitStart+contentHits.size())browse(offset,3);
      else contentOffset=offset;
     }
    }
    case PRESET->applyPreset();
   }
   return;
  }
  if(iconsOnly()&&row>=20&&row<20+contentRows()){
   if((b&0x4000)!=0){pendingUninstall=localContent.get(contentOffset+row-20);uninstallReturnRow=row-16;page=14;row=0;}
   else row-=16;
   return;
  }
  int slot=row-4;
  if(slot<0||slot>=contentRows()){row=0;return;}
  if((b&0x4000)!=0){if(packBrowse)importPack(visibleHit(slot));else modDetails(slot);return;}
  if((b&0x1000)!=0){
   if(packBrowse)return;
   if(contentInstalled){var item=localContent.get(contentOffset+slot);pickVersion(item.project(),item.title());}
   else{var hit=visibleHit(slot);pickVersion(hit.id(),hit.title());}
   return;
  }
  if((b&0x8000)!=0&&contentInstalled){pendingUninstall=localContent.get(contentOffset+slot);uninstallReturnRow=row;page=14;row=0;return;}
  int cols=columns(),index=contentOffset+slot,next=index;
  if((b&0x10)!=0){if(index<cols){rememberMods();row=0;return;}next-=cols;}
  else if((b&0x40)!=0&&index/cols+1<(contentTotal+cols-1)/cols)next+=cols;
  else if((b&0x80)!=0&&slot%cols>0)next--;
  else if((b&0x20)!=0&&slot%cols<cols-1&&slot+1<contentRows())next++;
  if(contentInstalled)moveInstalled(next,false);else moveSearch(next);
  rememberMods();
 }
 private void applyPreset(){
  if(!confirmPreset){confirmPreset=true;message="Check updates and allow Sodium pair changes? Backup kept.";cached=null;return;}
  confirmPreset=false;
  var instance=detail;
  runTask("CONTENT",attempt->{
   var game=library.game(instance);
   try(var checker=fabric.dependencies(instance.version)){
    (instance.couch?modrinth.forCouch(instance.hybrid):modrinth).installVR(game,instance.version,instance.loader,checker,(text,done,size)->{
     synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}
    },()->cancelled(attempt),true);
    library.defaultContentInstalled(instance);
   }
   synchronized(this){if(!cancelled(attempt)){
    localContent=displayMods(instance,contentKind);if(contentInstalled){allInstalled=localContent;filterInstalled(contentOffset);}contentQueue=modrinth.queue(game);
    message=(instance.couch?"Shader":"VR")+" preset installed. Choose a shader pack in Vitrail.";feedback("success");cached=null;
   }}
  });
 }
 private void showInstalled(){
  if(!approvedView)browseStart=contentOffset;approvedView=confirmPreset=false;contentInstalled=true;contentOffset=installedStart;row=3;
  allInstalled=localContent=List.of();contentTotal=0;browse();
 }
 private void searchInput(int b)throws Exception{
  boolean shader=contentKind==ProsperoModrinth.Kind.SHADER;
  if((b&0x300)!=0){
   if(contentTotal>0)moveSearch(contentOffset+(row>=4&&row<4+capacity()?row-4:0)+((b&0x200)!=0?capacity():-capacity()),true);
   return;
  }
  if(row<4||row>=16){
   if((b&0x80)!=0)row=switch(row){case 1->0;case 3->1;case SHADOW_BUTTON->3;case INSTALLED_BUTTON->shader?SHADOW_BUTTON:3;default->0;};
   if((b&0x20)!=0)row=switch(row){case 0->1;case 1->3;case 3->shader?SHADOW_BUTTON:INSTALLED_BUTTON;default->INSTALLED_BUTTON;};
   if((b&0x40)!=0&&contentRows()>0){row=4;return;}
   if((b&0x4000)==0)return;
   if(row==0){stopThumbnails();beginName(12);return;}
   if(row==1){downloadQueue();return;}
   if(row==3){
    installedGrid=!installedGrid;
    int offset=Math.min(lastOffset(),contentOffset/columns()*columns());
    if(offset<hitStart||Math.min(contentTotal,offset+capacity())>hitStart+contentHits.size())browse(offset,3);
    else contentOffset=offset;
    return;
   }
   if(row==SHADOW_BUTTON&&shader){shadowScale=ProsperoShaderSettings.toggle(library.game(detail));message="Shadow map scale "+shadowScale+"% next launch.";return;}
   if(row==INSTALLED_BUTTON)showInstalled();
   return;
  }
  int slot=row-4,index=contentOffset+slot,cols=columns();
  if(slot>=contentRows()){row=0;return;}
  if((b&0x10)!=0){if(index<cols)row=0;else moveSearch(index-cols);return;}
  if((b&0x40)!=0){if(index/cols+1<(contentTotal+cols-1)/cols)moveSearch(index+cols);return;}
  if((b&0x80)!=0&&slot%cols>0){row--;return;}
  if((b&0x20)!=0&&slot%cols<cols-1&&slot+1<contentRows()){row++;return;}
  if((b&0x4000)==0)return;
  var hit=visibleHit(slot);
  if(contentQueue.stream().anyMatch(q->q.project().equals(hit.id())&&q.kind()==contentKind)){
   modrinth.toggle(library.game(detail),new ProsperoModrinth.Selection(hit.id(),hit.title(),contentKind));
   contentQueue=modrinth.queue(library.game(detail));message="Removed from queue";return;
  }
  var matches=localContent.stream().filter(i->i.project().equals(hit.id())).toList();
  if(matches.size()==1){
   stopThumbnails();pendingUninstall=matches.getFirst();uninstallReturnRow=row;page=14;row=0;return;
  }
  if(!matches.isEmpty()){showInstalled();return;}
  modrinth.toggle(library.game(detail),new ProsperoModrinth.Selection(hit.id(),hit.title(),contentKind));
  contentQueue=modrinth.queue(library.game(detail));
 }
 private boolean installedGrid,installedIcons;
 private boolean iconsOnly(){return contentInstalled&&installedIcons;}
 private int installedFilter,installedStart,browseStart;
 private String installedQuery="";
 private List<ProsperoModrinth.Local> allInstalled=List.of();
 private int columns(){return iconsOnly()?8:installedGrid?4:1;}
 private int capacity(){return iconsOnly()?16:installedGrid?12:8;}
 private void filterInstalled(int start){
  String term=installedQuery.toLowerCase(Locale.ROOT);
  localContent=allInstalled.stream().filter(i->installedFilter==0||i.disabled()==(installedFilter==2))
    .filter(i->i.title().toLowerCase(Locale.ROOT).contains(term)||i.filename().toLowerCase(Locale.ROOT).contains(term)).toList();
  contentTotal=localContent.size();
  int last=Math.max(0,(contentTotal+columns()-1)/columns()*columns()-capacity());
  contentOffset=Math.min(last,start/columns()*columns());
 }
 private void afterInstalledChange(List<ProsperoModrinth.Local> locals,int index){
  allInstalled=locals;filterInstalled(contentOffset);
  row=contentTotal==0?0:4+Math.min(contentRows()-1,Math.max(0,index-contentOffset));
 }
 private void moveInstalled(int index,boolean remove){
  int col=columns();
  index=Math.max(0,Math.min(index,contentTotal-1));
  if(index<contentOffset)contentOffset=index/col*col;
  if(index>=contentOffset+capacity())contentOffset=index/col*col+col-capacity();
  row=(remove?20:4)+index-contentOffset;
 }
 private boolean installedInput(int b){
  int cols=columns(),base=row>=20?20:4,slot=row-base;
  if((b&0x300)!=0){
   if(contentTotal>0){
    int step=(b&0x200)!=0?capacity():-capacity();
    int target=contentOffset+Math.max(0,slot)+step;
    contentOffset=Math.clamp(contentOffset+step,0,lastOffset());
    moveInstalled(target,false);
   }
   return true;
  }
  if(row<4||row>=4+capacity()&&row<20){
   boolean mods=contentKind==ProsperoModrinth.Kind.MOD;
   if((b&0x80)!=0)row=!mods&&row==2?0:Math.max(0,row-1);
   if((b&0x20)!=0)row=!mods&&row==0?2:Math.min(3,row+1);
   if((b&0x40)!=0&&contentRows()>0){row=4;return true;}
   if((b&0x4000)!=0){
    if(row==0)beginName(12);
    if(row==1&&mods){installedFilter=(installedFilter+1)%3;filterInstalled(0);}
    if(row==2){
     if(installedIcons){installedIcons=false;installedGrid=false;}
     else if(installedGrid)installedIcons=true;
     else installedGrid=true;
     filterInstalled(contentOffset);
    }
    if(row==3){
     installedStart=contentOffset;contentInstalled=false;contentOffset=browseStart/columns()*columns();
     hitStart=0;contentHits=List.of();contentTotal=0;row=INSTALLED_BUTTON;browse();
    }
   }
   return true;
  }
  if(slot>=contentRows()){row=0;return true;}
  int index=contentOffset+slot;
  if((b&0x10)!=0){
   if(index<cols)row=base==20?3:0;
   else moveInstalled(index-cols,base==20);
  }else if((b&0x40)!=0){
   if(index/cols+1<(contentTotal+cols-1)/cols)moveInstalled(index+cols,base==20);
  }else if((b&0x80)!=0){
   if(base==20)row-=16;
   else if(slot%cols>0)row+=15;
  }else if((b&0x20)!=0){
   if(base==4)row+=16;
   else if(slot%cols<cols-1&&index+1<contentTotal)row-=15;
  }else if((b&0x8000)!=0){row=20+slot;return false;}
  return (b&0x4000)==0;
 }
 private int contentRows(){return contentInstalled?Math.min(capacity(),Math.max(0,localContent.size()-contentOffset)):Math.min(capacity(),Math.max(0,hitStart+contentHits.size()-contentOffset));}
 private void contentInput(int buttons)throws Exception {
  if(!confirmPack.isEmpty()&&buttons!=0&&buttons!=0x4000){
   confirmPack="";message="";cached=null;if((buttons&0x2000)!=0)return;
  }
  if(confirmPreset&&(row!=PRESET||(buttons!=0&&buttons!=0x4000))){confirmPreset=false;message="";cached=null;}
  if((buttons&0x2000)!=0){if(busy){cancel();message=packBrowse?"Modpack task cancelled.":"Cancelled. Verified downloads are kept.";}else{rememberMods();stopThumbnails();page=5;row=2+contentKind.ordinal();}return;}
  if(busy)return;
  if(buttons==0)return;
  if(contentKind==ProsperoModrinth.Kind.MOD){modInput(buttons);return;}
  if(!contentInstalled){searchInput(buttons);return;}
  if(installedInput(buttons))return;
  if(row>=20){pendingUninstall=localContent.get(contentOffset+row-20);uninstallReturnRow=row;page=14;row=0;return;}
  message="Select Uninstall to remove this pack.";
 }
 private ProsperoModrinth.SodiumChange pendingSodium;
 private int sodiumReturnRow;
 private void downloadQueue(){downloadQueue(null);}
 private void downloadQueue(ProsperoModrinth.SodiumChange approved){
  stopThumbnails();
    var instance=detail;message="Preparing download queue";completed=0;total=1;runTask("CONTENT",attempt->{
   try(var checker="fabric".equals(instance.loader)?fabric.dependencies(instance.version):null){
    (instance.couch?modrinth.forCouch(instance.hybrid):instance.psvr2?modrinth.forVR():modrinth.forLoader(instance.loader)).downloadQueued(library.game(instance),instance.version,instance.loader,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt),file->{String icon=modrinth.icon(library.game(instance),file.project(),"",()->cancelled(attempt));synchronized(this){if(!cancelled(attempt)){activeContentIcon=icon;cached=null;}}},checker,approved);
   }catch(ProsperoModrinth.ConfirmSodium prompt){
    synchronized(this){
     if(!cancelled(attempt)&&detail==instance&&page==12){
      pendingSodium=prompt.change;sodiumReturnRow=row;page=9;row=0;
      message="";cached=null;
     }
    }
    return;
   }finally{
    synchronized(this){if(!cancelled(attempt)){contentQueue=modrinth.queue(library.game(instance));localContent=displayMods(instance,contentKind);if(contentInstalled){allInstalled=localContent;filterInstalled(contentOffset);}activeContentIcon="";cached=null;}}
   }
   synchronized(this){if(!cancelled(attempt)){message="Downloads and required dependencies complete.";feedback("success");cached=null;}}
  });

 }
 private String[] desktopInput(int command){
  int deviceTag=command>>>28;
  if(deviceTag==4){physicalEditing=(command&255)==1;cached=null;return state();}
  if(deviceTag==2||deviceTag==3||(deviceTag==1&&(command&0x8000)!=0))physicalEditing=true;
  int tag=command>>>28;
  if(tag==5){physicalEditing=true;return tickModel(command&0xffff);}
  if(tag==1){
   int expected=(command>>>20)&255,kind=(command>>>16)&15,target=command&0x7fff;
   if(expected!=page||page==5&&kind==3&&target==2&&!canUseMods())return state();
   boolean click=(command&0x8000)!=0;
   if(page==19&&kind==3){
    if(busy)return state();
    if(worldPane!=WorldPane.SAVES){
     if(target<7){
      int index=packCursor/7*7+target;
      if(index>=panelCount())return state();
      if(packCursor!=index){selectPanel(index);message="";cached=null;}
      return click?tickModel(0x4000):state();
     }
     if(!click)return state();
     return tickModel(switch(target){
      case 22->0x4000;case 23->worldPane==WorldPane.GAMES?0x80:0x8000;
      case 24->worldPane==WorldPane.GAMES?0x20:0x1000;
      case 25->worldPane==WorldPane.GAMES?0x8000:0x80;case 26->0x20;case 27->0x2000;default->0;
     });
    }
    if(worlds.isEmpty()&&target!=26)return state();
    if(target<7&&worldFirst+target<worlds.size())worldSelected=worldFirst+target;
    else if(target<22||target>27)return state();
   }
   if(kind==0){if(page==19||page==STORAGE_PAGE)return state();if(click&&target<3&&page!=6&&!(page>=7&&page<=11)&&page!=14)selectTab(target);}
   else if(kind==1&&page==0&&target>=0&&target<=library.instances().size()){selected=target;top=false;if(click)return tickModel(0x4000);}
   else if(kind==2&&page==6&&!physicalEditing&&target<40){key=target;if(click)return tickModel(0x4000);}
   else if(kind==4&&page==6&&target<5){if(physicalEditing&&target<3)return state();if(!physicalEditing)key=40+target;if(click){int[] actions={0x1000,0x200,0x100,0x2000,0x8000};return tickModel(actions[target]);}}
   else if(kind==4&&click){if(page==6&&physicalEditing&&target<3)return state();int[] actions={0x1000,0x200,0x100,0x2000,0x8000,0x80,0x20,0x8000,0x1000};if(target<actions.length)return tickModel(actions[target]);}
   else if(kind==5&&page==0){if(click)cardPage(target==0?-1:1);}
   else if(kind==3&&(page==10?target<choices().size():page==13?target<ProsperoInput.ROWS:page==2?target<SETTINGS_ROWS:page==STORAGE_PAGE?target<2:target<32||(page==12&&target<=40))){row=target;top=false;if(click)return tickModel(0x4000);}
  }else if(tag==2){int key=command&255;
   if(key==1)return tickModel(page==6?0x8000:0x4000);
   if(key==2&&page==6){if(!keyboard.isEmpty())keyboard=keyboard.substring(0,keyboard.offsetByCodePoints(keyboard.length(),-1));}
   if(key==3||key==4){if(page==6)return state();if(page==7||page==9||page==11||page==14)row=1-row;else if(page==10||page==13)return tickModel(key==3?0x40:0x10);else return tickModel(key==3?0x800:0x400);}
  }else if(tag==3&&page==6&&!busy){char ch=(char)(command&127);if(ch>=32&&ch<127&&keyboard.length()<keyboardLimit())keyboard+=ch;}
  cached=null;return state();
 }
 private String[] tickModel(int buttons){
  if(tilePlan!=null){
   if((buttons>>>28)==0&&(buttons&0x2000)!=0){cancel();tileFailed("cancelled");}
   else if(tileConfirm){
    if((buttons>>>28)==0&&(buttons&0x4000)!=0){tileConfirm=false;cached=null;}
   }else if(tilePending&&!busy)verifyTile();
   return state();
  }
  if(busy&&"PLAYIT".equals(task)){
   if((buttons>>>28)==0&&(buttons&0x2000)!=0){cancel();message="Link cancelled.";}
   return state();
  }
  if(!guestLogin.isEmpty()){
   if((buttons>>>28)==0&&(buttons&0x2000)!=0){
    cancel();finishGuestLogin();message="Guest sign-in cancelled.";
   }
   return state();
  }
  if((buttons>>>28)!=0){boolean before=desktopDispatch;desktopDispatch=true;try{return desktopInput(buttons);}finally{desktopDispatch=before;}}
  if(buttons!=0&&!desktopDispatch)physicalEditing=false;
  try{
   if(page==19){if(buttons!=0){worldInput(buttons);cached=null;}return state();}
   if(page==STORAGE_PAGE){
    if(buttons!=0){storageInput(buttons);cached=null;}
    return state();
   }
   if(page==15){
    if((buttons&0x2000)!=0){stopWeb();page=5;row=8;if(webFromWorlds){webFromWorlds=false;row=9;worldTask(null,null);}}
    else if(!webMutating&&web!=null){var status=web.status();if(!status.addresses().isEmpty()&&(buttons&0xa0)!=0)webAddress=Math.floorMod(webAddress+((buttons&0x20)!=0?1:-1),status.addresses().size());}
    if(buttons!=0)cached=null;return state();
   }
   if(webMutating)return state();
   if(page==14){
    if(busy)return state();
    if((buttons&0x2000)!=0){page=12;row=uninstallReturnRow;pendingUninstall=null;}
    else{if((buttons&0x90)!=0)row=0;if((buttons&0x60)!=0)row=1;
     if((buttons&0x4000)!=0){if(row==0){page=12;row=uninstallReturnRow;pendingUninstall=null;}
      else{var instance=detail;var item=pendingUninstall;message="Uninstalling "+item.filename();runTask("UNINSTALL",attempt->{boolean cleaned=removeMod(instance,item);var locals=displayMods(instance,contentKind);synchronized(this){if(!cancelled(attempt)){if(contentInstalled)afterInstalledChange(locals,contentOffset+uninstallReturnRow-(uninstallReturnRow>=20?20:4));else{localContent=locals;row=uninstallReturnRow;}page=12;pendingUninstall=null;message="Uninstalled "+item.filename()+(cleaned?".":". Storage cleanup pending.");feedback("success");cached=null;}}});}
     }
    }if(buttons!=0)cached=null;return state();
   }
   if(page==13){
    if((buttons&0x2000)!=0){page=controlsFromInstance?4:2;row=controlsFromInstance?0:SETTINGS_CONTROLS;controlsFromInstance=false;}
    else{
     if((buttons&0x90)!=0)row=Math.max(0,row-1);
     if((buttons&0x60)!=0)row=Math.min(ProsperoInput.ROWS-1,row+1);
     if((buttons&0x4000)!=0)editBinding();
    }
    if(buttons!=0)cached=null;return state();
   }
   if(page==12){contentInput(buttons|((buttons&0xc00)>>2));if(buttons!=0)cached=null;return state();}
   if(page==10){int count=choices().size();
    if(dropdownKind==HORIZON_CONTENT&&(buttons&0x1000)!=0&&rustContent.pending.size()>0){
     openHorizon("sync","",rustContent.category);cached=null;return state();
    }
    if(dropdownKind==HORIZON_CONTENT&&(buttons&0x300)!=0)row=Math.clamp(row+((buttons&0x200)!=0?8:-8),0,count-1);
    if((dropdownKind==MOD_DETAILS||dropdownKind==MOD_REQUIREMENTS)&&(buttons&0x2000)!=0)message="";if(dropdownKind==MOD_VERSION_PICKER){if((buttons&0x2000)!=0)message="";if((buttons&0x300)!=0)row=Math.clamp(row+((buttons&0x200)!=0?8:-8),0,count-1);}if(dropdownKind==1||dropdownKind==2){if((buttons&0x80)!=0&&row%8>0)row--;if((buttons&0x20)!=0&&row%8<7&&row+1<count)row++;if((buttons&0x10)!=0)row=Math.max(row%8,row-8);if((buttons&0x40)!=0&&row+8<count)row+=8;}else{if((buttons&0x10)!=0)row=Math.max(0,row-1);if((buttons&0x40)!=0)row=Math.min(count-1,row+1);if((buttons&0x80)!=0)row=Math.max(0,row-1);if((buttons&0x20)!=0)row=Math.min(count-1,row+1);}if((buttons&0x2000)!=0){page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;}else if((buttons&0x4000)!=0&&count>0)choose();if(buttons!=0)cached=null;return state();}
   if(page==9&&pendingSodium!=null){
    if(busy)return state();
    if((buttons&0x90)!=0)row=0;
    if((buttons&0x60)!=0)row=1;
    if((buttons&0x6000)!=0){
     var change=pendingSodium;pendingSodium=null;page=12;
     boolean accept=row==1&&(buttons&0x2000)==0;row=sodiumReturnRow;
     if(accept)downloadQueue(change);
     else message="Sodium kept. Vitrail is still in the queue.";
    }
    if(buttons!=0)cached=null;
    return state();
   }
   if(page==9){
    if((buttons&0x2000)!=0){page=5;row=6;}
    else if((buttons&0x4008)!=0&&busy){message="Wait for the current task before deleting an instance.";feedback("error");}
    else{if((buttons&0x90)!=0)row=0;if((buttons&0x60)!=0)row=1;
     if((buttons&0x4000)!=0){if(row==0){page=5;row=6;}else{var deleting=detail;
     boolean cleaned=library.delete(detail);
     if(deleting.couch)try{ProsperoGuestAccounts.store(library,deleting).clear();}catch(Exception failed){cleaned=false;}
     detail=null;selected=0;page=0;tab=0;top=false;row=0;message=cleaned?"Instance and its worlds permanently deleted.":"Instance removed. Storage cleanup will finish on next launch.";}}}
    if(buttons!=0)cached=null;return state();
   }
   if(page==11){
    if((buttons&0x8)!=0){guideReturn=11;guideTab=tab;guideTop=top;guideSection=SENSE_GUIDE?5:0;page=8;cached=null;return state();}
    if((buttons&0x80)!=0)row=1;if((buttons&0x20)!=0)row=0;
    if((buttons&0x2000)!=0){cancel();page=4;row=0;launchPrepared=false;awaitingTutorial=false;}
    else if((buttons&0x4000)!=0){if(row==0){library.settings().showControls=!library.settings().showControls;library.save();}else if(launchPrepared){awaitingTutorial=false;launch=true;}else message="Preparing Minecraft. Continue when loading is ready.";}
    if(buttons!=0)cached=null;return state();
   }
   if(page==7){if((buttons&0x80)!=0)row=1;if((buttons&0x20)!=0)row=0;if((buttons&0x4000)!=0){if(row==0){library.settings().showIntro=!library.settings().showIntro;library.save();}else{page=0;tab=0;row=0;}}if(buttons!=0)cached=null;return state();}
   if(page==8){if((buttons&0x2008)!=0){page=guideReturn;tab=guideTab;top=guideTop;}else if((buttons&0x220)!=0)guideSection=(guideSection+1)%GUIDE_COUNT;else if((buttons&0x180)!=0)guideSection=Math.floorMod(guideSection-1,GUIDE_COUNT);if(buttons!=0)cached=null;return state();}
   if(page==6){keyboard(buttons);if(buttons!=0)cached=null;return state();}
   if((buttons&0x8)!=0){guideReturn=page;guideTab=tab;guideTop=top;guideSection=SENSE_GUIDE?5:0;page=8;cached=null;return state();}
   if((buttons&0xc00)!=0){moveTab((buttons&0x800)!=0?1:-1);return state();}
   if((buttons&0x2000)!=0){if(busy){cancel();message="Cancelled. Verified downloads are kept.";}if(page==5&&detail!=null){page=4;top=false;row=1;cached=null;return state();}int keep=(page==4||page==5)&&detail!=null?library.instances().indexOf(detail):0;page=tabPage();top=false;row=0;selected=Math.max(0,keep);cached=null;return state();}
   if(page==0&&(buttons&0x300)!=0){cardPage((buttons&0x200)!=0?1:-1);cached=null;return state();}
   if(top){if((buttons&0xa0)!=0){moveTab((buttons&0x20)!=0?1:-1);return state();}if((buttons&0x4040)!=0){top=false;row=0;}cached=null;return state();}
   if(page==4&&detail!=null&&!detail.horizon()&&!busy&&!webMutating&&migrationWorker==null&&(buttons&0x1000)!=0){
    pruneSeats();dropdown(HOME_TILE,0);cached=null;return state();
   }
   if(page==4&&!top&&detail!=null&&!detail.mcvr()&&!detail.horizon()&&!busy&&(buttons&0x8000)!=0){
    controlsFromInstance=true;page=13;row=0;listFirst=0;cached=null;return state();
   }
   if(page==4&&detail!=null&&detail.mcvr()&&(buttons&0x8000)!=0){
    if(!busy&&!webMutating&&migrationWorker==null){
     if(!detail.hybrid){
      library.modules(detail,3,0);row=0;
      message="Both mods enabled. Toggle VR inside Minecraft.";
     }else message="Toggle VR inside Minecraft. Manage each mod under Installed.";
    }else message="Wait for the current task to finish.";
    cached=null;return state();
   }
   if(page==0){navigateCards(buttons);
    if((buttons&0x4000)!=0&&!top){if(selected==library.instances().size())createInstance();else{detail=library.instances().get(selected);tileNotice=tileError="";page=4;row=0;}}
    if(buttons!=0)cached=null;return state();
   }
   if(page==5){
    if((buttons&0x80)!=0){if(row==3&&canUseMods())row=2;else if(row==7)row=4;else if(row==6)row=5;else if(row==8)row=9;}
    if((buttons&0x20)!=0){if(row==2)row=3;else if(row==4)row=7;else if(row==5)row=6;else if(row==9)row=8;}
    if((buttons&0x10)!=0){if(row==0)top=true;else row=switch(row){case 1->0;case 2,3->1;case 4->canUseMods()?2:3;case 7->3;case 5->9;case 6->8;case 8->7;case 9->4;default->7;};}
    if((buttons&0x40)!=0)row=switch(row){case 0->1;case 1->canUseMods()?2:3;case 2->4;case 3->canUseMods()?7:4;case 4->9;case 7->8;case 8->6;case 9->5;default->row;};
   }else if((buttons&0x10)!=0){if(row==0)top=true;else row--;}
   if(page!=5&&(buttons&0x40)!=0)row=Math.min(page==1?4:page==2?SETTINGS_ROWS-1:page==3?sharingRow():page==4?detail!=null&&detail.horizon()?3:((detail!=null&&detail.couch)||(ProsperoChannel.offline()&&offlineAccount!=null)?3:2):page==5?6:2,row+1);
   int direction=(buttons&0x80)!=0?-1:(buttons&0x20)!=0?1:0;
   if(!top&&page==1&&direction!=0&&!busy){if(row==0&&draftLoader<FABRIC_MCVR&&!versions.isEmpty()){versionChoice=Math.floorMod(versionChoice+direction,versions.size());selectVanilla17();if(!customName)draftName=defaultName(versions.get(versionChoice).id());}if(row==3)draftIcon=Math.floorMod(draftIcon+direction,ProsperoLibrary.ICONS.length);}
   if(!top&&page==5&&row==1&&direction!=0)library.icon(detail,Math.floorMod(detail.icon+direction,ProsperoLibrary.ICONS.length));
   if(!top&&page==2&&direction!=0&&(buttons&0x4000)==0)settingsInput(direction,false);
   if((buttons&0x4000)!=0){
    if(!top&&page==1&&!busy){if(row==0){if(versions.isEmpty())catalog();else{dropdown(0,versionChoice);cached=null;return state();}}if(row==1){dropdown(6,draftLoader);cached=null;return state();}if(row==2)beginName(1);if(row==3){dropdown(1,draftIcon);cached=null;return state();}if(row==4){if(versions.isEmpty())throw new java.io.IOException("Choose a version first");detail=library.add(draftName,versions.get(versionChoice).id(),draftIcon,draftLoader==0?"vanilla":draftLoader==HORIZON?"horizon":draftLoader==3?"neoforge":"fabric",false,draftLoader==FABRIC_MCVR,draftLoader==FABRIC_MCVR);selected=library.instances().size()-1;page=4;row=0;install(false);customName=false;draftName=defaultName(versions.get(versionChoice).id());}}
    else if(page==2)settingsInput(0,true);
    else if(page==3&&!busy){if(row==sharingRow()){previousLinks=library.previousLinks();dropdown(SHARING,0);}else if(row==0)microsoftAccount();else if(ProsperoChannel.tempGameTest()){if(row==1)chooseLocalProfile();else if(row==2)editLocalProfile();}}
    else if(!top&&page==4){if(row==0){play();cached=null;return state();}else if(row==1){page=5;row=0;}else if(row==2&&!busy){if(detail.horizon())toggleHorizonAccount();else dropdown(9,0);cached=null;return state();}else if(row==3&&!busy){if(detail.horizon())horizonMenu("settings");else if(detail.couch)guestAccounts();else playOffline();}}
    else if(page==5){
     if(detail.horizon()&&(row>=2&&row<=4||row>=7&&row<=9)){
      horizonMenu(switch(row){case 2->"mods";case 3->"shaders";case 4->"packs";case 7->"servers";case 8->"skins";default->"worlds";});
      cached=null;return state();
     }
     if(row==9){worldTask(null,null);cached=null;return state();}if(row==8){openWeb();return state();}if(row==7){duplicateInstance();cached=null;return state();}if(row>=2&&row<=4&&!busy){openContent(ProsperoModrinth.Kind.values()[row-2]);cached=null;return state();}if(row==0)beginName(5);if(row==1){dropdown(2,detail.icon);cached=null;return state();}if(row==5){page=4;row=0;}if(row==6){if(busy){message="Wait for the current task before deleting an instance.";feedback("error");}else{page=9;row=0;}}}
   }
   if(buttons!=0)cached=null;
  }catch(Exception error){
   message=friendly(error);
   feedback("error");
  }
  return state();
 }
 private long rateAt,rateDone;private double rate;private String rateTask="";
 /** Smoothed transfer speed and remaining time for byte-based tasks; empty until a stable sample exists. */
 private String transferRate(){
  long now=System.nanoTime();
  if(!busy||total<=1||"REFRESH".equals(task)){rateAt=0;rate=0;rateTask="";return "";}
  if(!task.equals(rateTask)||rateAt==0||completed<rateDone){rateTask=task;rateAt=now;rateDone=completed;rate=0;return "";}
  long elapsed=now-rateAt;
  if(elapsed>=500_000_000L){double sample=(completed-rateDone)*1e9/elapsed;rate=rate==0?sample:rate*0.7+sample*0.3;rateAt=now;rateDone=completed;}
  return rateText(rate,total-completed);
 }
 static String rateText(double bytesPerSecond,long remaining){
  if(bytesPerSecond<32*1024||remaining<=0)return "";
  long seconds=(long)Math.ceil(remaining/bytesPerSecond);
  String left=seconds<60?seconds+" s left":seconds<3600?(seconds+59)/60+" min left":seconds/3600+" h "+seconds%3600/60+" min left";
  return String.format(Locale.ROOT,"  ·  %.1f MB/s  ·  %s",bytesPerSecond/1048576.0,left);
 }
 private String[] state(){
  if(page==15&&System.currentTimeMillis()-webStateAt>500){cached=null;webStateAt=System.currentTimeMillis();}
  if(cached!=null)return cached;String[] f=new String[FIELD_COUNT];Arrays.fill(f,"");
  f[0]="Instances";f[1]="OFF";f[2]=message;f[3]=code;f[4]=uri;f[5]=localProfileSelected()?"Offline profile":session==null?"Not signed in":session.name;f[6]=detail!=null&&!launchable(detail.version,detail.loader)?"Coming soon":ProsperoChannel.tempGameTest()&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis()))?"Sign in to play":detail!=null&&detail.ready?(ProsperoChannel.tempGameTest()?"Play":"Play demo"):"Download & play";if(detail!=null&&ProsperoVersions.release121(detail.version)&&developmentTest(detail.version,detail.loader)&&f[6].equals("Play"))f[6]=experimental(detail.version,detail.loader)?"Play experimental build":"Play development build";f[7]=page==0?"L1 / R1 Tabs     L2 / R2 Pages     D-PAD Navigate     X Select":page==10&&(dropdownKind==1||dropdownKind==2)?"D-PAD Choose icon     X Use icon     CIRCLE Cancel":page==10&&(dropdownKind==8||dropdownKind==5)?"D-PAD / Hover Preview     X Save     CIRCLE Cancel":page==10||page==13?"D-PAD Scroll     X Confirm     CIRCLE Back":page==8?"L2 / R2 Pages     LEFT / RIGHT Pages     CIRCLE Back":page==11||page==7?"LEFT / RIGHT Choose     X Confirm":page==9||page==14?(row==1?"Hold X  Confirm     CIRCLE  Cancel":"X  Select     CIRCLE  Cancel"):busy?"CIRCLE Cancel":"L1 / R1 Pages     X Select     CIRCLE Back     OPTIONS Controls";f[8]=busy?task:localProfileSelected()?"OFFLINE PROFILE":session==null?"MICROSOFT ACCOUNT":"CONNECTED";f[9]=""+selected;f[10]=launch?"LAUNCH":"WAIT";f[11]=""+page;f[12]=""+tab;f[13]=""+library.instances().size();f[14]=""+(selected/8*8);f[15]=""+(top?-1:row);f[16]=detail==null?"":detail.name;f[17]=detail==null?"":detail.version+" / "+detail.loaderLabel();f[18]=""+(detail==null?1:detail.icon);f[19]=detail==null?"":detail.ready?"READY":"NOT DOWNLOADED";f[20]=""+(total==0?0:Math.min(1000,completed*1000/total));f[21]=busy&&"REFRESH".equals(task)?completed+" / "+total+" checks":total>1?String.format(java.util.Locale.ROOT,"%.0f / %.0f MB",completed/1048576.0,total/1048576.0)+transferRate():"";f[22]=draftName;f[23]=versions.isEmpty()?"Select to refresh versions":versions.get(versionChoice).id();f[24]=""+draftIcon;f[25]=ProsperoLibrary.resolutionLabel(library.settings().resolution);f[26]=""+library.settings().workers;f[27]=library.settings().snapshots?"ON":"OFF";f[28]=top?"TOP":"CONTENT";f[29]=keyboard;f[30]=library.settings().reducedMotion?"ON":"OFF";f[31]=""+key;
  var all=library.instances();int start=selected/8*8;
  f[13]=""+(all.size()+1);for(int i=0;i<8&&start+i<=all.size();i++){int at=32+i*4;if(start+i==all.size()){f[at]="";f[at+2]="-1";f[at+3]="ADD";}else{var instance=all.get(start+i);if(page==0)f[i<7?96+i:125]=library.artwork(instance);f[at]=instance.name;f[at+1]=instance.version+(!"vanilla".equals(instance.loader)?" / "+instance.loaderLabel():"");f[at+2]=""+instance.icon;f[at+3]=!launchable(instance.version,instance.loader)?"Coming soon":experimental(instance.version,instance.loader)?"Experimental":ProsperoVersions.release121(instance.version)&&developmentTest(instance.version,instance.loader)?"Dev test":"";}}
  if((page==4||page==5)&&detail!=null)f[96]=library.artwork(detail);
  if(page==10){if(dropdownKind==HORIZON_CONTENT)f[7]="X  Change     L1 / R1  Page     TRIANGLE  Apply     CIRCLE  Back";if(dropdownKind==MOD_REQUIREMENTS)f[7]="D-PAD  Read     CIRCLE  Back to mods";if(dropdownKind==MOD_DETAILS)f[7]="X  Select action     CIRCLE  Back";if(dropdownKind==MOD_VERSION_PICKER)f[7]="X  Queue selection     L2 / R2  Jump     CIRCLE  Cancel";List<String> options=choices();f[109]=options.stream().max(Comparator.comparingInt(String::length)).orElse("");int first=dropdownKind==1||dropdownKind==2?0:visibleListFirst(options.size());f[107]=first>0?options.get(first-1):"";f[108]=first+8<options.size()?options.get(first+8):"";f[82]=switch(dropdownKind){case MOD_REQUIREMENTS->requirementsTitle;case WORLD_RESTORE->"Restore a new copy";case HOME_TILE->"PS5 Home / "+detail.name;case TILE_LIST->"Delete shortcut / "+detail.name;case TILE_DELETE->"Delete shortcut?";case TILE_COPY->"Standalone apps need shared storage";case HORIZON_CONTENT->rustContent.title();case SHARING->"playit.gg / Public LAN";case MOD_DETAILS->modHeading;case MOD_VERSION_PICKER->versionTitle+" / Fabric "+detail.version;case GUEST_PICKER->"Guest accounts";case GUEST_REMOVE->pendingGuest.label()+"?";case 0->"Choose version";case 1,2->"Choose instance icon";case 3->"Game resolution";case MEMORY_PICKER->"Java memory (restart required)";case 4->"Parallel downloads";case 6->"Choose loader";case 7->"Choose key or mouse button";case 8->"Color theme";case 9->"Repair download";default->"Animated background";};f[83]=""+options.size();f[84]=""+first;for(int i=0;i<8&&first+i<options.size();i++)f[85+i]=options.get(first+i);f[93]=""+dropdownKind;}
  if(page==9&&pendingSodium!=null){
   f[103]="SODIUM";
   String from=pendingSodium.from().split("[+]",2)[0];
   if(!from.matches("[A-Za-z0-9._-]{1,36}"))from="(installed)";
   f[85]="Vitrail 0.13.0-beta works with Sodium 0.9.2 on Fabric 26.3. Replace Sodium "+from+" in this instance? Other mods may need the newer version.";
  }
  if(page==14&&pendingUninstall!=null){f[82]="Uninstall this file?";f[85]=pendingUninstall.filename();f[96]=contentIcons.getOrDefault(pendingUninstall.project(),"");f[70]="Only this file is removed. Worlds and settings are kept. Mods that depend on it may stop working.";}
  if(page==13){
   int count=ProsperoInput.ROWS,first=visibleListFirst(count);
   f[109]=java.util.stream.IntStream.range(0,count).mapToObj(this::bindingLabel).max(Comparator.comparingInt(String::length)).orElse("");
   f[82]="Controller keybinds";f[107]=first>0?bindingLabel(first-1):"";f[108]=first+7<count?bindingLabel(first+7):"";
   f[83]=""+count;f[84]=""+first;
   for(int n=0;n<7&&first+n<count;n++)f[85+n]=bindingLabel(first+n);
   f[70]="Built-in SDL controls. Touchpad clicks apply in gameplay. Controlify manages its own bindings.";
  }
  if(page==8||page==11)f[109]=ProsperoInput.KEYBOARD.get(library.settings().inputExtras[0]);

  if(page==19&&worldPane!=WorldPane.SAVES)panelState(f);
  else if(page==19){
   f[7]=busy?"CIRCLE  Cancel":"X  Select     SQUARE  Minigames     OPTIONS  Modrinth     TRIANGLE  Browser     CIRCLE  Back";
   f[93]=""+Math.min(7,worlds.size()-worldFirst);f[84]=""+(worldSelected-worldFirst);
   for(int i=0;i<7&&worldFirst+i<worlds.size();i++){
    var item=worlds.get(worldFirst+i);
    f[32+i]=item.name();f[42+i]=item.info()+"    "+worldSizes.getOrDefault(item.path(),"");
   }
   if(!worlds.isEmpty()){
    var entry=worlds.get(worldSelected);f[85]=entry.name();
    f[86]=entry.backups().isEmpty()?"No backups yet":"Latest backup   "+ProsperoWorlds.stamp(entry.backups().getFirst());
    f[87]=(worldSelected+1)+" of "+worlds.size()+" worlds";
   }
  }
  if(page==5)f[103]=detail!=null&&detail.horizon()?"HORIZON":canUseMods()?"FABRIC":"VANILLA";
  if(page==1)f[82]=draftLoaderLabel();
  if(page==12){f[82]=contentKind.title;f[83]=""+contentTotal;f[84]=""+contentOffset;f[91]=""+contentQueue.size();f[92]=contentQuery.isEmpty()?"Search Modrinth...":contentQuery;f[93]=""+contentRows();f[103]=packBrowse?"PACKS":contentInstalled?"INSTALLED":approvedView?"APPROVED":"BROWSE";f[102]=activeContentIcon;for(int n=0;n<contentRows();n++){
   if(contentInstalled){
    var item=localContent.get(contentOffset+n);
    f[iconsOnly()?32+n:111+n]=(item.disabled()?"[D] ":"[I] ")+item.title();
    if(n<4)f[85+n]=f[iconsOnly()?32+n:111+n];
    f[n<6?96+n:125+n-6]=contentIcons.getOrDefault(item.project(),"");
   }
   else{
    var hit=visibleHit(n);
    boolean queued=contentQueue.stream().anyMatch(q->q.project().equals(hit.id())&&q.kind()==contentKind);
    boolean installed=localContent.stream().anyMatch(i->i.project().equals(hit.id()));
    String label=contentQueue.stream().filter(q->q.project().equals(hit.id())&&q.kind()==contentKind).map(ProsperoModrinth.Selection::label).findFirst().orElse("");
    f[111+n]=(queued?"[X] ":installed?"[I] ":"[ ] ")+hit.title()+(label.isEmpty()?"":" "+label);
    if(n<4)f[85+n]=f[111+n];
    f[32+n]=approvedView?hit.description():String.format(Locale.ROOT,"%,d downloads",hit.downloads());
    f[n<6?96+n:125+n-6]=contentIcons.getOrDefault(hit.id(),"");
   }
  }
  f[123]=iconsOnly()?"ICONS":installedGrid?"GRID":"LIST";
  if(!contentInstalled)f[7]=contentKind==ProsperoModrinth.Kind.MOD?"X  Select     TRIANGLE  Versions     L1/R1 or L2/R2  Jump     CIRCLE  Back":"D-PAD  Navigate     X  Select     L1/R1 or L2/R2  Jump     CIRCLE  Back";
  if(contentInstalled){
   f[7]="D-PAD  Navigate     "+(contentKind==ProsperoModrinth.Kind.MOD?"X  Toggle     TRIANGLE  Versions     ":"")+"SQUARE  Uninstall     L1/R1 or L2/R2  Jump     CIRCLE  Back";
   f[92]=installedQuery.isEmpty()?"Search installed…":installedQuery;
   f[124]=contentKind!=ProsperoModrinth.Kind.MOD?"":installedFilter==0?"All mods":installedFilter==1?"Enabled":"Disabled";
  }
  f[70]=approvedView?(detail.couch?"New installs include the approved set. Shader preset updates graphics only.":detail.psvr2?"Apply VR preset checks compatible updates, including Fabric API and experimental Vitrail.":"Tested on Fabric 26.3. TV entries tested in Couch Co-op."):contentInstalled?"":contentKind==ProsperoModrinth.Kind.MOD?"Fabric mods for "+detail.version+". Required dependencies included.":contentKind==ProsperoModrinth.Kind.SHADER&&!canUseMods()?"Shaders require a compatible modded instance.":contentKind==ProsperoModrinth.Kind.SHADER?(ProsperoGraphics.zink(detail.version,detail.loader)?"Iris: use a Fabric instance, install matching Iris from Mods, then choose your pack in-game.":"Vitrail: install the mod from Mods, then choose your pack in-game."):"Downloaded packs are available in Minecraft Resource Packs.";}

  f[80]=localProfileSelected()?"":avatar;f[81]=localProfileSelected()?library.settings().localPlayer:session==null?"Sign in":session.name;f[94]=library.settings().showControls?"ON":"OFF";f[95]=page==12?(hasApproved()?(approvedView?"Browse":"Approved"):contentKind==ProsperoModrinth.Kind.SHADER?"SHADOWS: "+shadowScale+"%":""):launchPrepared?"READY":"WAIT";
  f[77]=""+feedbackSerial;f[78]=feedbackCue;f[79]=library.settings().vibration?"ON":"OFF";
  if(page==12&&detail!=null&&contentKind==ProsperoModrinth.Kind.MOD){
   f[124]=installedFilter==0?"All mods":installedFilter==1?"Enabled":"Disabled";
   f[95]=offersPreset()?(confirmPreset?"Confirm preset":detail.couch?"Apply shader preset":"Apply VR preset"):"";
   f[107]=detail.loaderLabel()+"   "+detail.version+"   /   "+detail.name;
   f[7]="X  Select / Details     TRIANGLE  Versions     L1/R1 or L2/R2  Jump     CIRCLE  Back";
   if(!contentInstalled&&contentQuery.isEmpty())f[92]=approvedView?"Search approved":"Search Modrinth";
   if(packBrowse){
    f[95]="";
    f[7]="X  Create new instance     L1/R1 or L2/R2  Jump     CIRCLE  Back";
    if(contentQuery.isEmpty())f[92]="Search modpacks";
    f[70]="Fabric "+detail.version+"   /   Installs required client files in a new instance. Only install trusted packs.";
   }
   if(row==PRESET)f[70]="Optional preset includes Fabric API, Sodium, Sodium Extra, ImmediatelyFast and Vitrail.";
   else if(row==APPROVED_TAB&&!hasApproved())f[70]="Approved mods are available for Fabric 26.3.";
  }
  if(page==7){f[102]=Welcome.qr;f[108]=Welcome.invite.substring(8);}
  if(page==15){
   f[7]="CIRCLE  Close browser management";f[107]=web==null?webError:web.status().state();f[108]="";f[109]="";f[110]="";
   if(web!=null){var status=web.status();if(!status.addresses().isEmpty()&&status.state().equals("Ready")){
    webAddress=Math.floorMod(webAddress,status.addresses().size());String address="http://"+status.addresses().get(webAddress)+":"+status.port()+"/i";
    f[108]=address;f[109]=web.pairing();f[110]=(webAddress+1)+" / "+status.addresses().size();
    f[102]=qrMatrix(address);
   }}
  }
  f[105]=physicalEditing?"PHYSICAL":"CONTROLLER";f[106]=keyboardReturn==3?"Offline username":keyboardReturn==12?(contentInstalled?"Search installed":"Search content"):keyboardReturn==19?(worldPane==WorldPane.SAVES?"Rename world":"Search data packs"):keyboardReturn==5?"Rename instance":"Instance name";
  if(page==4&&detail!=null&&lastFailure!=null&&detail.id.equals(lastFailure.instance())){
   f[107]=lastFailure.reason().title;f[108]=lastFailure.reason().action;
  }
  if(page==STORAGE_PAGE){
   f[7]="D-PAD  Navigate     X  Select     CIRCLE  Back";
   f[82]=confirmingCleanup?"CONFIRM":usage==null?"WAIT":usage.reclaimable>0?"READY":"EMPTY";
   f[83]=usage==null?"…":ProsperoLibraryUsage.size(Arrays.stream(usage.bytes).sum());
   f[84]=usage==null?"…":ProsperoLibraryUsage.size(usage.reclaimable);
   for(int i=0;i<8;i++)f[85+i]=usage==null?"…":ProsperoLibraryUsage.size(usage.bytes[i]);
   if(usage!=null){
    long largest=Arrays.stream(usage.bytes).max().orElse(0);
    for(int i=0;i<8;i++)f[111+i]=""+Math.round(usage.bytes[i]*1000.0/Math.max(1,largest));
   }
  }
  if(page==2){
   f[7]="L1 / R1  Tabs     X  Select     CIRCLE  Back     OPTIONS  Controls";
   settingsFirst=Math.min(settingsFirst,row);
   if(row>=settingsFirst+SETTINGS_VISIBLE)settingsFirst=row-SETTINGS_VISIBLE+1;
   f[85]=heap==null?ProsperoHeap.LABELS.get(ProsperoHeap.SIZES.indexOf(8)):ProsperoHeap.LABELS.get(heap.selected);
   if(losslessStatus.isEmpty())refreshLossless();
   f[87]=losslessStatus;
   f[86]=heap==null?"Restart MCVR after changing the preset.":heap.detail();
   f[83]=Integer.toString(SETTINGS_ROWS);f[84]=Integer.toString(settingsFirst);
  }
  f[104]=""+(page==10&&dropdownKind==8?row:library.settings().theme);f[75]=""+(page==10&&dropdownKind==5?row+1:library.settings().background);f[76]=BACKGROUNDS[library.settings().background-1];
  f[73]=ProsperoChannel.label();f[74]=page==8?""+guideSection:"";
  if(page==8)f[95]=""+GUIDE_COUNT;
  if(page==11&&SENSE_GUIDE&&detail!=null&&detail.psvr2){
   f[74]="5";
   f[7]="LEFT / RIGHT Choose     X Confirm     OPTIONS Controls";
  }
  f[71]=ProsperoChannel.tempGameTest()?"LOCAL":ProsperoChannel.offline()&&offlineAccount!=null&&offlineAccount.valid(System.currentTimeMillis())?"OFFLINE":"";f[72]=ProsperoChannel.tempGameTest()?library.settings().localPlayer:offlineAccount==null?"":offlineAccount.name;
  if(page==4&&detail!=null&&detail.mcvr()){
   f[82]=detail.hybrid?"Auto  /  TV or VR + TV":detail.modeLabel()+"  /  SQUARE  Restore both mods";
   f[83]=library.shareEnabled(detail)?"Public LAN on  /  Accounts":"LAN local  /  Accounts";
   if(detail.couch)f[71]="COUCH";
  }
  if(page==4&&detail!=null){
   f[7]="X  Select     TRIANGLE  PS5 Home     CIRCLE  Back";
   if(tileConfirm){f[107]="Open "+detail.name+"?";f[108]="X  Verify saved accounts and play       Circle  Cancel";f[7]="X  Continue      CIRCLE  Cancel";}
   else if(tilePlan!=null){f[107]="Starting "+detail.name;f[108]="Checking "+tileStage+". Circle cancels.";}
   else if(!tileError.isEmpty()){f[107]="PS5 debug / "+tileError;f[108]="Launch stopped. Check Accounts and Guest Accounts, then save the shortcut again.";}
   else if(!tileNotice.isEmpty()){f[107]="PS5 Home";f[108]=tileNotice;}
  }
  if(page==3&&guestLogin.isEmpty()){
   f[82]=!library.linked()?"Link playit.gg":library.settings().publicLan?"playit.gg  /  Public LAN on":"playit.gg  /  Local LAN";
   if(busy&&"PLAYIT".equals(task))f[107]=claimUrl;
  }
  if(!guestLogin.isEmpty()){f[71]="GUEST";f[5]=guestLogin;f[80]="";f[8]="GUEST SIGN-IN";}
  f[69]=detail!=null&&launchable(detail.version,detail.loader)?"SUPPORTED":"PENDING";if(page!=12&&page!=13&&page!=14)f[70]=versions.isEmpty()?"":snapshot(versions.get(versionChoice).id())?versions.get(versionChoice).id()+" / supported snapshot. Use a separate world.":draftSupported(versions.get(versionChoice).id())?(ProsperoChannel.tempGameTest()?versions.get(versionChoice).id()+" use a Microsoft account or an offline profile.":versions.get(versionChoice).id()+" demo can launch on this build."):"Download available. Play support coming soon.";if(page==1&&draftJava17())f[70]=(ProsperoFabric.java17Supported(versions.get(versionChoice).id())?"Vanilla or experimental Fabric":"Vanilla only")+" / Back up worlds first.";if(page==1&&draftLoader==3)f[70]="Experimental NeoForge / First setup can take several minutes";if(page==1&&draftLoader==FABRIC_MCVR)f[70]="26.3 / TV, PS VR2 or VR + TV / Switch with Square before launch";f[68]=library.settings().showIntro?"ON":"OFF";f[67]="Data and downloads: "+library.root;f[66]=lowercase?"LOWER":"UPPER";f[64]=busy?"BUSY":"IDLE";f[65]=detail!=null&&ProsperoGraphics.zink(detail.version,detail.loader)?detail.version+" full game / native GLFW/Zink gameplay":detail!=null&&!launchable(detail.version,detail.loader)?"Download available. Play support coming soon.":detail!=null&&snapshot(detail.version)?detail.version+" / native SDL gameplay":((detail==null?"26.3":detail.version)+(ProsperoChannel.tempGameTest()?" full game / native ":" demo / native ")+(detail!=null&&"26.2".equals(detail.version)?"GLFW/SDL gameplay":"SDL gameplay"));if(page==4&&!busy&&detail!=null&&detail.id.equals(migratingId))f[2]=migrationStatus;if(page==1&&draftLoader==HORIZON)f[70]="Rust client 26.4.1 / Separate sign-in and shared Horizon worlds.";
  if(page==4&&detail!=null&&!detail.mcvr()&&!detail.horizon())f[7]="X  Select     SQUARE  Controller settings     CIRCLE  Back";
  if(page==4&&detail!=null&&detail.horizon()){
   f[6]="Open Horizon";f[7]="X  Select     CIRCLE  Back";f[71]="HORIZON";
   f[17]="26.4.1 / Horizon (Rust)";f[107]="Prospero Horizon / Experimental";
   boolean match=horizonLinked()&&session!=null&&!localProfileSelected()&&session.id.equalsIgnoreCase(detail.horizonAccount);
   if(match)f[6]="Open as "+session.name;
   f[83]=horizonLinked()?"MCVR login / On":"MCVR login / Off";
   f[108]=horizonLinked()?"Configure your profile here. Quit Game returns to MCVR. Downloads apply on Play or Apply.":"Enable MCVR login to share a Minecraft session in /data/horizon until MCVR reopens. Only use on a trusted PS5.";
   f[65]="Worlds and native mods are shared by Horizon profile. Use MCVR login for online play.";
  }
  return cached=f;
 }
 synchronized String[] arguments(Path ignoredWork,Path ignoredAssets)throws Exception {
  if(!launch||detail==null||receipt==null)throw new IllegalStateException("No installed instance selected");
  if(offlineLaunch){if(!ProsperoChannel.offline())throw new java.io.IOException("Offline launch is unavailable in the Demo branch");offlineAccount=ProsperoOfflineAccount.load(library.root,System.currentTimeMillis());if(offlineAccount==null)throw new java.io.IOException("Offline profile needs verification");}
  boolean local=!localLaunchName.isEmpty();
  if(local){
   if(!ProsperoChannel.tempGameTest())throw new java.io.IOException("Local profiles are unavailable in this build.");
   ProsperoLibrary.localPlayerName(localLaunchName);
  }
  boolean full=ProsperoChannel.tempGameTest()&&!offlineLaunch&&!local;
  if(full&&(session==null||!session.valid(System.currentTimeMillis())))throw new java.io.IOException("Your session expired. Sign in again before launching.");
  String player=local?localLaunchName:full?session.name:offlineLaunch?offlineAccount.name:"PS5Demo",id=local?UUID.nameUUIDFromBytes(("OfflinePlayer:"+localLaunchName).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString():full?session.id:offlineLaunch?offlineAccount.id:UUID.nameUUIDFromBytes("OfflinePlayer:PS5Demo".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
  java.util.List<String> args=new java.util.ArrayList<>(java.util.List.of("--username",player,"--uuid",id,"--accessToken",full?session.accessToken():"0","--version",detail.version,"--versionType",snapshot(detail.version)?"snapshot":"release","--gameDir",library.game(detail).toString(),"--assetsDir",cacheRoot.resolve("assets").toString(),"--assetIndex",receipt.assetIndex,"--width",""+ProsperoLibrary.RESOLUTIONS[library.settings().resolution][0],"--height",""+ProsperoLibrary.RESOLUTIONS[library.settings().resolution][1]));if(!full&&!local){args.add(0,"--disableChat");args.add(0,"--disableMultiplayer");if(!offlineLaunch)args.add(0,"--demo");}  if(ProsperoGraphics.vulkan(detail.version,receipt.window))java.util.Collections.addAll(args,"--graphicsBackend","vulkan");if(neo!=null)args.addAll(Arrays.asList(neo.p.args()));return args.toArray(String[]::new);
 }
 @Override public String toString(){return "ProsperoCraft launcher [credentials redacted]";}
}
