import net.fabricmc.mappingio.*;
import net.fabricmc.mappingio.tree.*;
import net.fabricmc.mappingio.adapter.*;
import net.fabricmc.mappingio.format.*;
import java.nio.file.*;
import java.util.*;
class MapGen {
public static void main(String...args)throws Exception{
 var t=new MemoryMappingTree();
 MappingReader.read(Path.of("inter"),t);
 MappingReader.read(Path.of("moj"),MappingFormat.PROGUARD_FILE,new MappingNsRenamer(new MappingSourceNsSwitch(t,"official"),Map.of("source","named","target","official")));
 try(var w=MappingWriter.create(Path.of("maps.tiny"),MappingFormat.TINY_2_FILE)){t.accept(w);}
}}
