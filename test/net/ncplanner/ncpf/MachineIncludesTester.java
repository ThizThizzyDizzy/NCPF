package net.ncplanner.ncpf;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.io.File;
import java.io.StringReader;
import java.nio.file.Files;
import java.util.List;
import net.ncplanner.ncpf.io.NcpfJsonConverter;
import net.ncplanner.ncpf.structure.NcpfRoot;
import net.ncplanner.ncpf.structure.element.RecipeElement;
import net.ncplanner.ncpf.structure.module.MachineRecipesModule;

public class MachineIncludesTester{
    public static void main(String[] args) throws Exception{
        String json = """
            {
              "version": 1,
              "configuration": {},
              "modules": {
                "ncpf:machine_recipes": {
                  "machines": {
                    "test:source": {
                      "recipes": [
                        {"type":"recipe","name":"test:timed","modules":{"ncpf:recipe_processing":{"time":200,"power":5}}},
                        {"type":"recipe","name":"test:untimed"}
                      ],
                      "modules":{"ncpf:machine_includes":{"includes":[{"machine":"test:consumer"}]}}
                    },
                    "test:consumer": {
                      "recipes":[{"type":"recipe","name":"test:direct"}],
                      "modules":{"ncpf:machine_includes":{"includes":[
                        {"machine":"test:source","time":50},
                        {"machine":"test:missing"}
                      ]}}
                    },
                    "test:outer": {
                      "modules":{"ncpf:machine_includes":{"includes":[
                        {"machine":"test:consumer","time_multiplier":0.5,"power_multiplier":2}
                      ]}},
                      "recipes":[]
                    }
                  }
                }
              },
              "addons": [{
                "modules":{
                  "ncpf:machine_recipes":{
                    "machines":{
                      "test:consumer":{
                        "recipes":[],
                        "modules":{"ncpf:machine_includes":{"includes":[
                          {"machine":"test:source","time_multiplier":0.5,"power":20,"power_multiplier":3},
                          {"machine":"test:extra"}
                        ]}}
                      },
                      "test:extra":{"recipes":[{"type":"recipe","name":"test:added"}]}
                    }
                  }
                }
              }]
            }
            """;
        NcpfRoot root = NcpfJsonConverter.parseJson(new JsonReader(new StringReader(json)));
        var machines = MachineRecipesModule.collectMachines(root.modules, root.addons);
        var recipes = MachineRecipesModule.getEffectiveRecipes(machines, "test:outer");
        var names = recipes.stream().map(entry -> ((RecipeElement)entry.recipe()).name).toList();
        require(names.equals(List.of("test:direct", "test:timed", "test:untimed", "test:added")), "recipe order and cycle handling");
        require(recipes.get(1).time()==50f&&recipes.get(1).power()==40f, "chained overrides and addon replacement");
        require(recipes.get(2).time()==null&&recipes.get(2).power()==40f, "multiplying an omitted value");
        require(recipes.get(0).time()==null&&recipes.get(3).power()==null, "direct and additional recipes");
        var source = MachineRecipesModule.getEffectiveRecipes(machines, "test:source");
        require(source.getFirst().time()==200f&&source.getFirst().power()==5f, "source processing");
        require(JsonParser.parseString(json).equals(NcpfJsonConverter.gson.toJsonTree(root.toRuntime().compile())), "exact JSON round trip after resolving");

        if(args.length>0){
            File file = new File(args[0]);
            NcpfRoot plannerator = NcpfJsonConverter.parseJson(file);
            var original = JsonParser.parseString(Files.readString(file.toPath())).getAsJsonObject()
                .getAsJsonObject("modules").getAsJsonObject("ncpf:machine_recipes");
            var serialized = NcpfJsonConverter.gson.toJsonTree(plannerator.modules).getAsJsonObject()
                .getAsJsonObject("ncpf:machine_recipes");
            require(electricFurnaceIncludes(original).equals(electricFurnaceIncludes(serialized)), "Plannerator include round trip");
            var catalog = MachineRecipesModule.collectMachines(plannerator.modules, plannerator.addons);
            var furnace = MachineRecipesModule.getEffectiveRecipes(catalog, "minecraft:furnace");
            var electric = MachineRecipesModule.getEffectiveRecipes(catalog, "nuclearcraft:electric_furnace");
            require(!furnace.isEmpty()&&furnace.size()==electric.size(), "Plannerator furnace family");
            require(electric.stream().allMatch(entry -> Float.valueOf(200).equals(entry.time())&&Float.valueOf(20).equals(entry.power())), "Plannerator furnace processing");
            System.out.println("Resolved "+electric.size()+" Plannerator Electric Furnace recipes");
        }
        System.out.println("Machine include checks passed");
    }

    private static JsonObject electricFurnaceIncludes(JsonObject catalog){
        return catalog.getAsJsonObject("machines").getAsJsonObject("nuclearcraft:electric_furnace")
            .getAsJsonObject("modules").getAsJsonObject("ncpf:machine_includes");
    }

    private static void require(boolean condition, String description){
        if(!condition)throw new AssertionError(description);
    }
}
