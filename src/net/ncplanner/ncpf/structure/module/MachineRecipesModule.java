package net.ncplanner.ncpf.structure.module;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.ncpf.registry.NcpfRegistered;
import net.ncplanner.ncpf.structure.NcpfAddon;
import net.ncplanner.ncpf.structure.NcpfModules;
import net.ncplanner.ncpf.structure.element.NcpfElement;
@NcpfRegistered("ncpf:machine_recipes")
public class MachineRecipesModule implements NcpfModule{
    public Map<String, Machine> machines = new LinkedHashMap<>();

    public static class Machine{
        public List<NcpfElement> recipes = new ArrayList<>();
        public NcpfModules modules;
    }

    /**
     * Collects machines in root and addon order into new containers. Recipe and module
     * objects are shared with the source, and later machine modules take precedence by key.
     */
    public static Map<String, Machine> collectMachines(NcpfModules modules, List<NcpfAddon> addons){
        Map<String, Machine> machines = new LinkedHashMap<>();
        addMachines(machines, modules);
        if(addons!=null){
            for(NcpfAddon addon : addons)addMachines(machines, addon.modules);
        }
        return machines;
    }

    private static void addMachines(Map<String, Machine> machines, NcpfModules modules){
        if(modules==null)return;
        MachineRecipesModule machineRecipes = modules.getModule(MachineRecipesModule.class);
        if(machineRecipes==null)return;
        machineRecipes.machines.forEach((id, source) -> {
            Machine machine = machines.computeIfAbsent(id, key -> new Machine());
            machine.recipes.addAll(source.recipes);
            if(source.modules!=null){
                if(machine.modules==null)machine.modules = new NcpfModules();
                machine.modules.putAll(source.modules);
            }
        });
    }
}
