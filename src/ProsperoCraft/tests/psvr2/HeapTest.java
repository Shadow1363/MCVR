import java.nio.file.*;
import java.util.Arrays;

public class HeapTest {
    public static void main(String[] args) throws Exception {
        Path root=Files.createTempDirectory("mcvr-memory-test");
        try {
            if (args.length==1) {
                // Fresh installs default to Standard, even with no prior config.
                run(root, args[0], "4", "3");
                run(root, args[0], "3", "3");
                Files.delete(root.resolve("mcvr-heap.cfg"));
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=4");
                run(root, args[0], "recovered", "3");
                run(root, args[0], "3", "4");
                run(root, args[0], "4", "4");
                run(root, args[0], "4", "5");
                run(root, args[0], "5", "5");
                run(root, args[0], "5", "6");
                run(root, args[0], "6", "6");
                run(root, args[0], "6", "7");
                run(root, args[0], "7", "7");
                run(root, args[0], "7", "8");
                run(root, args[0], "8", "8");
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=8");
                run(root, args[0], "recovered", "7");
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=7");
                run(root, args[0], "recovered", "4");
                run(root, args[0], "4", "6");
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=6");
                run(root, args[0], "recovered", "5");
                // Consume the setting but never enter Java, as in an interrupted startup.
                assert flags(root,args[0])[2].equals("-Dmcvr.heap=5");
                run(root, args[0], "recovered", "3");
                run(root, args[0], "3", "3");
                Files.writeString(root.resolve("mcvr-heap.cfg"),"9");
                run(root, args[0], "recovered", "3");
                Files.writeString(root.resolve("mcvr-heap.cfg"),"6 -XX:bad");
                run(root, args[0], "recovered", "3");
                System.out.println("PASS 3/4/5/6/7/8 GB memory selection, Java 25 limits, persistence, interruption and invalid config");
            } else {
                Path dir=Path.of(args[0]);
                String status=System.getProperty("mcvr.heap");
                assert status.equals(args[1]);
                int active=status.equals("recovered")?3:Integer.parseInt(status);
                long max=Runtime.getRuntime().maxMemory();
                assert max==((long)active<<30):max;
                var heap=new ProsperoHeap(dir,status,max);
                assert heap.selected==active-3;
                assert ProsperoHeap.LABELS.get(1).equals("Standard  4 GB");
                if (status.equals("recovered")) {
                    assert heap.detail().contains("Restored");
                    assert Files.readString(dir.resolve("mcvr-heap.cfg")).equals("3");
                }
                assert Files.notExists(dir.resolve("mcvr-heap.boot"));
                int next=Integer.parseInt(args[2]);
                heap.save(next-3);
                assert heap.selected==next-3;
                assert heap.detail().contains("Close and reopen")== (next!=active);
                assert Files.readString(dir.resolve("mcvr-heap.cfg")).equals(Integer.toString(next));
                try {heap.save(6);throw new AssertionError();} catch(java.io.IOException ok) {}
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
        String soft=switch(expected){case "4"->"3072";case "5"->"4096";case "6"->"5120";case "7"->"6144";case "8"->"7168";default->"2304";};
        assert options[1].equals("-XX:SoftMaxHeapSize="+soft+"m"):Arrays.toString(options);
        var java=new ProcessBuilder(System.getProperty("java.home")+"/bin/java","-ea","-Xms128m","-XX:+UseZGC",
            options[0],options[1],options[2],"-cp",System.getProperty("java.class.path"),"HeapTest",
            root.toString(),expected,next).inheritIO().start();
        assert java.waitFor()==0;
    }
}
