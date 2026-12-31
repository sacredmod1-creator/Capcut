import org.emocut.engine.Timeline;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class TimelineTest {
    static int checks;
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    static void rejects(Runnable r,String msg){try{r.run();throw new AssertionError(msg);}catch(IllegalArgumentException|IndexOutOfBoundsException expected){checks++;System.out.println("PASS "+msg);}}
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("emocut-engine-test");
        try {
            var a=new Timeline.Clip("00000000-0000-0000-0000-000000000001.mp4","Camera clip",Timeline.Kind.VIDEO,8_000_000,0,8_000_000);
            var b=new Timeline.Clip("00000000-0000-0000-0000-000000000002.jpg","Photo",Timeline.Kind.PHOTO,3_000_000,0,3_000_000);
            var t=new Timeline("Test",List.of()).append(a).append(b);
            check(t.durationUs()==11_000_000,"timeline duration");
            var t2=t.replace(0,a.trim(1_000_000,6_000_000)).move(1,0);
            check(t2.durationUs()==8_000_000&&t2.clips().get(0).equals(b),"trim and reorder");
            check(t.clips().get(0).equals(a),"immutability");
            Timeline.save(root.toFile(),t2); var read=Timeline.load(root.toFile());
            check(read.title().equals("Test")&&read.clips().equals(t2.clips()),"round-trip project");
            Timeline.save(root.toFile(),read.remove(1));check(Timeline.load(root.toFile()).clips().equals(List.of(b)),"atomic replacement");
            rejects(()->a.trim(-1,3),"negative trim rejected");
            rejects(()->a.trim(5,5),"empty trim rejected");
            rejects(()->a.trim(0,a.sourceUs()+1),"trim past source rejected");
            rejects(()->new Timeline.Clip("../unsafe.mp4","Bad",Timeline.Kind.VIDEO,1,0,1),"path traversal rejected");
            rejects(()->new Timeline(" ",List.of()),"blank project rejected");
            rejects(()->new Timeline("large",Collections.nCopies(51,a)),"clip count limit");
            rejects(()->t.move(0,5),"bad reorder rejected");
            try{Timeline.asset(root.toFile(),a);throw new AssertionError();}catch(FileNotFoundException expected){checks++;System.out.println("PASS missing media rejected");}
            Files.write(root.resolve("timeline.bin"),new byte[]{1,2,3});try{Timeline.load(root.toFile());throw new AssertionError();}catch(IOException expected){checks++;System.out.println("PASS corrupted document rejected");}
            Timeline.save(root.toFile(),t);check(Timeline.load(root.toFile()).clips().equals(t.clips()),"restore after invalid file");
            System.out.println(checks+" host checks passed.");
        }finally{try(var paths=Files.walk(root)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException e){throw new UncheckedIOException(e);}});}}
    }
}
