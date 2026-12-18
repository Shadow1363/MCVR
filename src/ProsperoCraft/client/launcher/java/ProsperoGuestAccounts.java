import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

/** Local links belong to an instance and a persistent couch UUID, never to a pad or name. */
final class ProsperoGuestAccounts {
 static final String DISPLAY="mcvr.guest.java.";
 static final class Problem extends Exception { Problem(String text){super(text);} }
 record Guest(UUID id,String name){}
 record Action(Guest guest,String label,boolean remove,int seat){
  Action(Guest guest,String label,boolean remove){this(guest,label,remove,0);}
 }
 private static final class Link {
  String javaId,name,refresh;
  Link(String id,String user,String credential){javaId=id;name=user;refresh=credential;}
 }
 private static final Gson JSON=new Gson();
 private final ProsperoAccountStore store;
 private final Map<UUID,Link> links=new LinkedHashMap<>();
 private final Map<UUID,Guest> profiles=new LinkedHashMap<>();

 static ProsperoAccountStore store(ProsperoLibrary library,ProsperoLibrary.Instance instance){
  return new ProsperoAccountStore(library.root,UUID.fromString(instance.id));
 }

 ProsperoGuestAccounts(ProsperoLibrary library,ProsperoLibrary.Instance instance)throws Exception {
  if(!instance.couch)throw new Problem("Choose a Fabric Couch Co-op instance.");
  store=store(library,instance);
  String saved=store.load();
  if(!saved.isEmpty()){
   var data=JsonParser.parseString(saved).getAsJsonObject();
   for(var pair:data.entrySet())links.put(UUID.fromString(pair.getKey()),JSON.fromJson(pair.getValue(),Link.class));
  }
  Path file=library.game(instance).resolve("config/couchcraft-profiles.json");
  if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))return;
  if(Files.size(file)>1048576)throw new Problem("Couch profile list is too large.");
  try(var in=Files.newBufferedReader(file)){
   for(var element:JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("profiles")){
    var profile=element.getAsJsonObject();
    UUID id=UUID.fromString(profile.get("id").getAsString());
    String name=profile.get("name").getAsString();
    if(name.matches("[A-Za-z0-9_]{3,16}"))profiles.put(id,new Guest(id,name));
   }
  }catch(RuntimeException bad){throw new Problem("Cannot read the couch profile list.");}
 }

 List<Action> actions(){return actions(Map.of());}
 List<Action> actions(Map<Integer,UUID> enabled){
  List<Action> result=new ArrayList<>();
  for(var guest:profiles.values()){
   var link=links.get(guest.id());
   result.add(new Action(guest,link==null?"Link Microsoft account - "+guest.name():
       "Verify "+guest.name()+" / "+link.name,false));
  }
  for(var pair:links.entrySet()){
   var guest=profiles.getOrDefault(pair.getKey(),new Guest(pair.getKey(),"Deleted profile"));
   result.add(new Action(guest,"Unlink "+guest.name()+" / "+pair.getValue().name,true));
  }
  for(int seat=1;seat<=3;seat++){
   UUID assigned=enabled.get(seat);
   for(var guest:profiles.values()){
    var link=links.get(guest.id());
    if(link==null)continue;
    boolean active=guest.id().equals(assigned);
    if(!active&&(assigned!=null||enabled.containsValue(guest.id())))continue;
    result.add(new Action(guest,(active?"Disable":"Enable")+" P"+(seat+1)+" online - "+link.name,false,seat));
   }
  }
  return List.copyOf(result);
 }

 boolean linked(UUID guest){return links.containsKey(guest);}
 void checkCapacity(UUID guest)throws Problem{
  if(!profiles.containsKey(guest))throw new Problem("Choose an existing guest.");
  if(!linked(guest)&&links.size()>=3)throw new Problem("Three guests linked. Unlink one first.");
 }
 ProsperoAuth.Session authenticate(UUID guest,ProsperoAuth auth,ProsperoAuth.View view,java.util.function.BooleanSupplier cancelled)throws Exception{
  checkCapacity(guest);
  var link=links.get(guest);
  return link==null?auth.signIn(view,cancelled):auth.resume(link.refresh,view,cancelled);
 }

 void save(UUID guest,String hostId,ProsperoAuth.Session verified,String refresh)throws Exception {
  checkCapacity(guest);
  if(verified.id.equalsIgnoreCase(hostId.replace("-","")))throw new Problem("The host already uses that account.");
  for(var pair:links.entrySet()){
   boolean sameAccount=pair.getValue().javaId.equalsIgnoreCase(verified.id);
   if(pair.getKey().equals(guest)&&!sameAccount)throw new Problem("Account changed. Unlink it before reconnecting.");
   if(!pair.getKey().equals(guest)&&sameAccount)throw new Problem("That Microsoft account is linked to another guest.");
  }
  if(refresh==null||refresh.isBlank())throw new Problem("Sign in again to save this account.");
  var next=new LinkedHashMap<>(links);
  next.put(guest,new Link(verified.id,verified.name,refresh));
  store.save(JSON.toJson(next));
  links.put(guest,next.get(guest));
 }

 void unlink(UUID id)throws Exception{
  var next=new LinkedHashMap<>(links);
  next.remove(id);
  if(next.isEmpty())store.clear();else store.save(JSON.toJson(next));
  links.remove(id);
 }

 // Only verified Java display names cross the launcher boundary.
 void publishNames(String hostId){
  links.forEach((id,link)->{
   if(profiles.containsKey(id)&&!link.javaId.equalsIgnoreCase(hostId.replace("-","")))
    System.setProperty(DISPLAY+id,link.name);
  });
 }
}
