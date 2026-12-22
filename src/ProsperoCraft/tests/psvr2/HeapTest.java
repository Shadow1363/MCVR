import java.nio.file.*;
import java.util.Arrays;

public class HeapTest {
    public static void main(String[] args) throws Exception {
        Path root=Files.createTempDirectory("mcvr-memory-test");
        try {
            if (args.length==1) {
                run(root,args[0],"8","8");
                Files.writeString(root.resolve("mcvr-heap.cfg"),"4");
                run(root,args[0],"8","3");
                String current="3";
                for(int gb : new int[]{3,5,6,7,8,10}) {
                    String next=Integer.toString(gb);
                    run(root,args[0],current,next);
                    current=next;
                }
                run(root,args[0],"10","10");
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=10");
                run(root,args[0],"recovered","8");
                for(String legacy : new String[]{"9","11","12"}) {
                    Files.writeString(root.resolve("mcvr-heap.cfg"),legacy);
                    run(root,args[0],"8","8");
                }
                Files.delete(root.resolve("mcvr-heap.cfg"));
                Files.writeString(root.resolve("mcvr-heap.boot"),"12");
                run(root,args[0],"recovered","3");
                Files.delete(root.resolve("mcvr-heap.cfg"));
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=8");
                run(root,args[0],"recovered","3");
                for(String invalid : new String[]{"13","04","1","10x","6 -XX:bad"}) {
                    Files.writeString(root.resolve("mcvr-heap.cfg"),invalid);
                    run(root,args[0],"recovered","3");
                }
                System.out.println("PASS 3, 5-8 and 10 GB selection, migration, defaults, interrupted 10/12 GB and invalid config");
            } else {
                Path dir=Path.of(args[0]);
                String status=System.getProperty("mcvr.heap");
                assert status.equals(args[1]);
                int active=status.equals("recovered")?3:Integer.parseInt(status);
                long max=Runtime.getRuntime().maxMemory();
                assert max==((long)active<<30):max;
                var heap=new ProsperoHeap(dir,status,max);
                assert heap.selected==ProsperoHeap.SIZES.indexOf(active);
                assert ProsperoHeap.SIZES.equals(java.util.List.of(3,5,6,7,8,10));
                assert ProsperoHeap.LABELS.get(heap.selected).contains(active+" GB");
                assert Files.readString(dir.resolve("mcvr-heap.cfg")).equals(Integer.toString(active));
                if (status.equals("recovered")) {
                    assert heap.detail().contains("Restored");
                    assert Files.readString(dir.resolve("mcvr-heap.cfg")).equals("3");
                }
                assert Files.notExists(dir.resolve("mcvr-heap.boot"));
                int next=Integer.parseInt(args[2]);
                heap.save(ProsperoHeap.SIZES.indexOf(next));
                assert heap.selected==ProsperoHeap.SIZES.indexOf(next);
                assert heap.detail().contains("Close and reopen")== (next!=active);
                assert Files.readString(dir.resolve("mcvr-heap.cfg")).equals(Integer.toString(next));
                try {heap.save(ProsperoHeap.SIZES.size());throw new AssertionError();} catch(java.io.IOException ok) {}
            }
        } finally {
            try(var files=Files.list(root)){for(var file:files.toList()) Files.delete(file);}
            Files.delete(root);
        }
    }

    static String[] flags(Path root,String binary)throws Exception {
        var helper=new ProcessBuilder(binary).directory(root.toFile()).start();
        String[] options=new String(helper.getInputStream().readAllBytes()).trim().split(" ");
        assert helper.waitFor()==0 && options.length==3;
        return options;
    }
    static void run(Path root,String binary,String expected,String next)throws Exception {
        String[] options=flags(root,binary);
        String soft=expected.equals("10") ? "8192" : expected.equals("recovered") || expected.equals("3") ? "2304" : Integer.toString((Integer.parseInt(expected)-1)*1024);
        assert options[1].equals("-XX:SoftMaxHeapSize="+soft+"m"):Arrays.toString(options);
        var java=new ProcessBuilder(System.getProperty("java.home")+"/bin/java","-ea","-Xms128m","-XX:+UseZGC",
            options[0],options[1],options[2],"-cp",System.getProperty("java.class.path"),"HeapTest",
            root.toString(),expected,next).inheritIO().start();
        assert java.waitFor()==0;
    }
}
