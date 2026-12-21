package net.ncplanner.ncpf.structure.module;
import java.util.ArrayList;
import java.util.List;
import net.ncplanner.ncpf.registry.NcpfRegistered;
@NcpfRegistered("ncpf:machine_includes")
public class MachineIncludesModule implements NcpfModule{
    public List<Include> includes = new ArrayList<>();

    public static class Include{
        public String machine;
        public Float time;
        public Float time_multiplier;
        public Float power;
        public Float power_multiplier;
    }

    MachineIncludesModule withAddon(MachineIncludesModule addon){
        MachineIncludesModule merged = new MachineIncludesModule();
        merged.includes.addAll(includes);
        for(Include include : addon.includes){
            if(include==null||include.machine==null)continue;
            int index = 0;
            while(index<merged.includes.size()){
                Include existing = merged.includes.get(index);
                if(existing!=null&&include.machine.equals(existing.machine))break;
                index++;
            }
            if(index==merged.includes.size())merged.includes.add(include);
            else merged.includes.set(index, include);
        }
        return merged;
    }
}
