package net.ncplanner.ncpf.structure.module;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    public record EffectiveRecipe(NcpfElement recipe, Float time, Float power){}

    /**
     * Collects machines in root and addon order into new containers. Recipe and module
     * objects are shared with the source. Later machine modules take precedence by key,
     * with includes merged by source machine ID.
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
                MachineIncludesModule existing = machine.modules.getModule(MachineIncludesModule.class);
                MachineIncludesModule incoming = source.modules.getModule(MachineIncludesModule.class);
                machine.modules.putAll(source.modules);
                if(existing!=null&&incoming!=null)machine.modules.setModule(existing.withAddon(incoming));
            }
        });
    }

    /**
     * Resolves a machine's own and included recipes from a machine map, such as the
     * result of collectMachines. Processing overrides are kept on the effective
     * entry and the original recipe element is shared.
     */
    public static List<EffectiveRecipe> getEffectiveRecipes(Map<String, Machine> machines, String machineId){
        return getEffectiveRecipes(machines, machineId, new HashSet<>());
    }

    private static List<EffectiveRecipe> getEffectiveRecipes(Map<String, Machine> machines, String machineId, Set<String> path){
        Machine machine = machineId==null?null:machines.get(machineId);
        if(machine==null||!path.add(machineId))return List.of();
        List<EffectiveRecipe> recipes = new ArrayList<>();
        for(NcpfElement recipe : machine.recipes){
            RecipeProcessingModule processing = recipe.modules==null?null:recipe.modules.getModule(RecipeProcessingModule.class);
            recipes.add(new EffectiveRecipe(recipe, processing==null?null:processing.time, processing==null?null:processing.power));
        }
        MachineIncludesModule includes = machine.modules==null?null:machine.modules.getModule(MachineIncludesModule.class);
        if(includes!=null){
            for(MachineIncludesModule.Include include : includes.includes){
                if(include==null)continue;
                for(EffectiveRecipe inherited : getEffectiveRecipes(machines, include.machine, path)){
                    Float time = applyOverride(inherited.time(), include.time, include.time_multiplier);
                    Float power = applyOverride(inherited.power(), include.power, include.power_multiplier);
                    recipes.add(new EffectiveRecipe(inherited.recipe(), time, power));
                }
            }
        }
        path.remove(machineId);
        return recipes;
    }

    private static Float applyOverride(Float inherited, Float override, Float multiplier){
        if(override!=null)return override;
        if(inherited!=null&&multiplier!=null)return inherited*multiplier;
        return inherited;
    }
}
